package com.bank.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bank.hr.dto.AttendanceDTO;
import com.bank.hr.dto.AttendanceLocationDTO;
import com.bank.hr.dto.AttendanceRuleDTO;
import com.bank.hr.dto.ChartDataVO;
import com.bank.hr.dto.PageQueryDTO;
import com.bank.hr.entity.Attendance;
import com.bank.hr.entity.AttendanceRule;
import com.bank.hr.entity.Employee;
import com.bank.hr.mapper.AttendanceMapper;
import com.bank.hr.mapper.AttendanceRuleMapper;
import com.bank.hr.mapper.EmployeeMapper;
import com.bank.hr.util.DateUtil;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AttendanceService {
    private static final Duration PAGE_CACHE_TTL = Duration.ofMinutes(10);
    private static final Duration QUERY_CACHE_TTL = Duration.ofMinutes(10);
    private static final Duration RULE_CACHE_TTL = Duration.ofMinutes(30);

    private final AttendanceMapper attendanceMapper;
    private final AttendanceRuleMapper attendanceRuleMapper;
    private final EmployeeMapper employeeMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private final RedisCacheService cacheService;
    private final NotificationService notificationService;
    private final KafkaEventPublisher kafkaEventPublisher;

    public AttendanceService(AttendanceMapper attendanceMapper,
                             AttendanceRuleMapper attendanceRuleMapper,
                             EmployeeMapper employeeMapper,
                             RedisTemplate<String, Object> redisTemplate,
                             RedisCacheService cacheService,
                             NotificationService notificationService,
                             KafkaEventPublisher kafkaEventPublisher) {
        this.attendanceMapper = attendanceMapper;
        this.attendanceRuleMapper = attendanceRuleMapper;
        this.employeeMapper = employeeMapper;
        this.redisTemplate = redisTemplate;
        this.cacheService = cacheService;
        this.notificationService = notificationService;
        this.kafkaEventPublisher = kafkaEventPublisher;
    }

    public Attendance today(String employeeId) {
        return cacheService.getOrLoad("attendance:today:" + employeeId, QUERY_CACHE_TTL,
                () -> findByEmployeeAndDate(employeeId, LocalDate.now()));
    }

    @Transactional(rollbackFor = Exception.class)
    public Attendance checkIn(String employeeId, AttendanceLocationDTO location) {
        AttendanceRule rule = activeRule();
        validateLocation(rule, location);
        validateCheckInTime(rule, LocalTime.now());
        LocalDate today = LocalDate.now();
        Attendance attendance = findByEmployeeAndDate(employeeId, today);
        if (attendance != null && attendance.getCheckInTime() != null) {
            throw new IllegalArgumentException("今日已签到");
        }
        LocalDateTime now = LocalDateTime.now();
        if (attendance == null) {
            attendance = new Attendance();
            attendance.setEmployeeId(employeeId);
            attendance.setAttendanceDate(today);
            attendance.setLeaveStatus(0);
        }
        attendance.setCheckInTime(now);
        attendance.setCheckInLongitude(BigDecimal.valueOf(location.getLongitude()));
        attendance.setCheckInLatitude(BigDecimal.valueOf(location.getLatitude()));
        attendance.setStatus(now.toLocalTime().isAfter(rule.getWorkStartTime()) ? "迟到" : "出勤");
        if (attendance.getId() == null) {
            attendanceMapper.insert(attendance);
        } else {
            attendanceMapper.updateById(attendance);
        }
        cacheCheckIn(employeeId, now);
        evictAttendanceCaches(employeeId);
        kafkaEventPublisher.publish("ATTENDANCE_CHECK_IN", employeeId, employeeId, attendancePayload(attendance));
        return attendance;
    }

    @Transactional(rollbackFor = Exception.class)
    public Attendance checkOut(String employeeId, AttendanceLocationDTO location) {
        AttendanceRule rule = activeRule();
        validateLocation(rule, location);
        validateCheckOutTime(rule, LocalTime.now());
        Attendance attendance = findByEmployeeAndDate(employeeId, LocalDate.now());
        if (attendance == null || attendance.getCheckInTime() == null) {
            throw new IllegalArgumentException("今日尚未签到");
        }
        if (attendance.getCheckOutTime() != null) {
            throw new IllegalArgumentException("今日已签退");
        }
        LocalDateTime now = LocalDateTime.now();
        attendance.setCheckOutTime(now);
        attendance.setCheckOutLongitude(BigDecimal.valueOf(location.getLongitude()));
        attendance.setCheckOutLatitude(BigDecimal.valueOf(location.getLatitude()));
        if (now.toLocalTime().isBefore(rule.getWorkEndTime()) && "出勤".equals(attendance.getStatus())) {
            attendance.setStatus("早退");
        }
        attendanceMapper.updateById(attendance);
        evictAttendanceCaches(employeeId);
        kafkaEventPublisher.publish("ATTENDANCE_CHECK_OUT", employeeId, employeeId, attendancePayload(attendance));
        return attendance;
    }

    public List<Attendance> myRecords(String employeeId, String month) {
        final String queryMonth = StringUtils.hasText(month) ? month : LocalDate.now().format(DateUtil.MONTH_FORMATTER);
        return cacheService.getOrLoad("attendance:records:" + employeeId + ":" + queryMonth, QUERY_CACHE_TTL, () -> {
            LocalDate start = DateUtil.monthStart(queryMonth);
            LocalDate end = DateUtil.nextMonthStart(queryMonth);
            return attendanceMapper.selectList(new LambdaQueryWrapper<Attendance>()
                    .eq(Attendance::getEmployeeId, employeeId)
                    .ge(Attendance::getAttendanceDate, start)
                    .lt(Attendance::getAttendanceDate, end)
                    .orderByDesc(Attendance::getAttendanceDate));
        });
    }

    @Transactional(rollbackFor = Exception.class)
    public Attendance applyLeave(String employeeId, AttendanceDTO dto) {
        if (dto.getStartDate() == null || dto.getEndDate() == null) {
            throw new IllegalArgumentException("请假日期不能为空");
        }
        if (dto.getEndDate().isBefore(dto.getStartDate())) {
            throw new IllegalArgumentException("结束日期不能早于开始日期");
        }
        if (!StringUtils.hasText(dto.getLeaveReason())) {
            throw new IllegalArgumentException("请填写请假原因");
        }
        Attendance first = null;
        LocalDate date = dto.getStartDate();
        while (!date.isAfter(dto.getEndDate())) {
            Attendance attendance = findByEmployeeAndDate(employeeId, date);
            if (attendance == null) {
                attendance = new Attendance();
                attendance.setEmployeeId(employeeId);
                attendance.setAttendanceDate(date);
            }
            attendance.setStatus("请假");
            attendance.setLeaveType(dto.getLeaveType());
            attendance.setLeaveReason(dto.getLeaveReason());
            attendance.setLeaveStatus(1);
            if (attendance.getId() == null) {
                attendanceMapper.insert(attendance);
            } else {
                attendanceMapper.updateById(attendance);
            }
            if (first == null) {
                first = attendance;
            }
            date = date.plusDays(1);
        }
        evictAttendanceCaches(employeeId);
        notificationService.notifyAdminLeaveCreated(first);
        kafkaEventPublisher.publish("LEAVE_APPLIED", employeeId, employeeId, attendancePayload(first));
        return first;
    }

    public List<Attendance> myLeaves(String employeeId) {
        return cacheService.getOrLoad("attendance:leaves:" + employeeId, QUERY_CACHE_TTL, () ->
                enrichEmployeeInfo(attendanceMapper.selectList(new LambdaQueryWrapper<Attendance>()
                        .eq(Attendance::getEmployeeId, employeeId)
                        .gt(Attendance::getLeaveStatus, 0)
                        .orderByDesc(Attendance::getAttendanceDate))));
    }

    public Page<Attendance> page(PageQueryDTO query) {
        final String key = "attendance:page:" + safePage(query.getPage()) + ":" + safeSize(query.getSize())
                + ":" + value(query.getKeyword()) + ":" + value(query.getMonth()) + ":" + value(query.getStatus());
        return cacheService.getOrLoad(key, PAGE_CACHE_TTL, () -> {
            Page<Attendance> page = new Page<Attendance>(safePage(query.getPage()), safeSize(query.getSize()));
            LocalDate start = null;
            LocalDate end = null;
            if (StringUtils.hasText(query.getMonth())) {
                start = DateUtil.monthStart(query.getMonth());
                end = DateUtil.nextMonthStart(query.getMonth());
            }
            LambdaQueryWrapper<Attendance> wrapper = new LambdaQueryWrapper<Attendance>()
                    .eq(StringUtils.hasText(query.getKeyword()), Attendance::getEmployeeId, query.getKeyword())
                    .eq(StringUtils.hasText(query.getStatus()), Attendance::getStatus, query.getStatus())
                    .ge(start != null, Attendance::getAttendanceDate, start)
                    .lt(end != null, Attendance::getAttendanceDate, end)
                    .orderByDesc(Attendance::getAttendanceDate)
                    .orderByAsc(Attendance::getEmployeeId);
            return enrichEmployeeInfo(attendanceMapper.selectPage(page, wrapper));
        });
    }

    @Transactional(rollbackFor = Exception.class)
    public Attendance updateStatus(Long id, AttendanceDTO dto) {
        Attendance attendance = attendanceMapper.selectById(id);
        if (attendance == null) {
            throw new IllegalArgumentException("考勤记录不存在");
        }
        attendance.setStatus(dto.getStatus());
        attendance.setLeaveStatus(dto.getLeaveStatus());
        attendance.setCheckInTime(dto.getCheckInTime());
        attendance.setCheckOutTime(dto.getCheckOutTime());
        attendanceMapper.updateById(attendance);
        evictAttendanceCaches(attendance.getEmployeeId());
        return attendance;
    }

    public AttendanceRule rule() {
        return cacheService.getOrLoad("attendance:rule:active", RULE_CACHE_TTL, this::activeRule);
    }

    @Transactional(rollbackFor = Exception.class)
    public AttendanceRule updateRule(AttendanceRuleDTO dto) {
        AttendanceRule rule = activeRule();
        if (StringUtils.hasText(dto.getLocationName())) {
            rule.setLocationName(dto.getLocationName());
        }
        if (dto.getLongitude() != null) {
            rule.setLongitude(BigDecimal.valueOf(dto.getLongitude()));
        }
        if (dto.getLatitude() != null) {
            rule.setLatitude(BigDecimal.valueOf(dto.getLatitude()));
        }
        if (dto.getAllowedDistanceMeters() != null) {
            rule.setAllowedDistanceMeters(Math.max(dto.getAllowedDistanceMeters(), 1));
        }
        if (dto.getWorkStartTime() != null) {
            rule.setWorkStartTime(dto.getWorkStartTime());
        }
        if (dto.getWorkEndTime() != null) {
            rule.setWorkEndTime(dto.getWorkEndTime());
        }
        if (dto.getCheckInStartTime() != null) {
            rule.setCheckInStartTime(dto.getCheckInStartTime());
        }
        if (dto.getCheckInEndTime() != null) {
            rule.setCheckInEndTime(dto.getCheckInEndTime());
        }
        if (dto.getCheckOutStartTime() != null) {
            rule.setCheckOutStartTime(dto.getCheckOutStartTime());
        }
        if (dto.getCheckOutEndTime() != null) {
            rule.setCheckOutEndTime(dto.getCheckOutEndTime());
        }
        if (dto.getEnabled() != null) {
            rule.setEnabled(dto.getEnabled());
        }
        validateRuleWindow(rule);
        attendanceRuleMapper.updateById(rule);
        evictAttendanceRuleCaches();
        notificationService.notifyEmployeesRuleUpdated(rule);
        kafkaEventPublisher.publish("ATTENDANCE_RULE_UPDATED", null, "ADMIN", rulePayload(rule));
        return rule;
    }

    @Transactional(rollbackFor = Exception.class)
    public Attendance approveLeave(Long id, boolean approved) {
        Attendance attendance = attendanceMapper.selectById(id);
        if (attendance == null || attendance.getLeaveStatus() == null || attendance.getLeaveStatus() == 0) {
            throw new IllegalArgumentException("请假记录不存在");
        }
        attendance.setLeaveStatus(approved ? 2 : 3);
        if (!approved && attendance.getCheckInTime() == null) {
            attendance.setStatus("缺勤");
        }
        attendanceMapper.updateById(attendance);
        evictAttendanceCaches(attendance.getEmployeeId());
        notificationService.notifyEmployeeLeaveReviewed(attendance, approved);
        kafkaEventPublisher.publish(approved ? "LEAVE_APPROVED" : "LEAVE_REJECTED", attendance.getEmployeeId(), "ADMIN", attendancePayload(attendance));
        return attendance;
    }

    public List<ChartDataVO> statusStats(String month) {
        final String queryMonth = StringUtils.hasText(month) ? month : LocalDate.now().format(DateUtil.MONTH_FORMATTER);
        return cacheService.getOrLoad("attendance:stats:" + queryMonth, QUERY_CACHE_TTL, () -> {
            List<Attendance> records = pageByMonth(queryMonth);
            Map<String, BigDecimal> stats = new LinkedHashMap<String, BigDecimal>();
            for (String status : Arrays.asList("出勤", "迟到", "早退", "缺勤", "出差", "请假")) {
                stats.put(status, BigDecimal.ZERO);
            }
            for (Attendance item : records) {
                String status = item.getStatus() == null ? "未知" : item.getStatus();
                stats.put(status, stats.containsKey(status) ? stats.get(status).add(BigDecimal.ONE) : BigDecimal.ONE);
            }
            List<ChartDataVO> result = new ArrayList<ChartDataVO>();
            for (Map.Entry<String, BigDecimal> entry : stats.entrySet()) {
                result.add(new ChartDataVO(entry.getKey(), entry.getValue()));
            }
            return result;
        });
    }

    public List<Map<String, Object>> workHours(String employeeId, String month) {
        final String queryMonth = StringUtils.hasText(month) ? month : LocalDate.now().format(DateUtil.MONTH_FORMATTER);
        return cacheService.getOrLoad("attendance:hours:" + employeeId + ":" + queryMonth, QUERY_CACHE_TTL, () -> {
            List<Attendance> records = myRecords(employeeId, queryMonth);
            List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
            for (Attendance record : records) {
                Map<String, Object> row = new LinkedHashMap<String, Object>();
                row.put("date", record.getAttendanceDate());
                row.put("status", record.getStatus());
                if (record.getCheckInTime() != null && record.getCheckOutTime() != null) {
                    row.put("hours", Duration.between(record.getCheckInTime(), record.getCheckOutTime()).toMinutes() / 60.0);
                } else {
                    row.put("hours", 0);
                }
                result.add(row);
            }
            return result;
        });
    }

    public long pendingLeaveCount() {
        return cacheService.getOrLoad("attendance:pending-leave-count", QUERY_CACHE_TTL,
                () -> attendanceMapper.selectCount(new LambdaQueryWrapper<Attendance>().eq(Attendance::getLeaveStatus, 1)),
                Long.class);
    }

    public long todayAttendanceCount() {
        return cacheService.getOrLoad("attendance:today-count:" + LocalDate.now(), QUERY_CACHE_TTL,
                () -> attendanceMapper.selectCount(new LambdaQueryWrapper<Attendance>()
                        .eq(Attendance::getAttendanceDate, LocalDate.now())
                        .isNotNull(Attendance::getCheckInTime)),
                Long.class);
    }

    private Attendance findByEmployeeAndDate(String employeeId, LocalDate date) {
        return attendanceMapper.selectOne(new LambdaQueryWrapper<Attendance>()
                .eq(Attendance::getEmployeeId, employeeId)
                .eq(Attendance::getAttendanceDate, date)
                .last("limit 1"));
    }

    private AttendanceRule activeRule() {
        AttendanceRule rule = attendanceRuleMapper.selectOne(new LambdaQueryWrapper<AttendanceRule>()
                .eq(AttendanceRule::getEnabled, 1)
                .orderByAsc(AttendanceRule::getId)
                .last("limit 1"));
        if (rule != null) {
            return rule;
        }
        rule = new AttendanceRule();
        rule.setLocationName("总行办公点");
        rule.setLongitude(new BigDecimal("116.397428"));
        rule.setLatitude(new BigDecimal("39.90923"));
        rule.setAllowedDistanceMeters(300);
        rule.setWorkStartTime(LocalTime.of(9, 0));
        rule.setWorkEndTime(LocalTime.of(18, 0));
        rule.setCheckInStartTime(LocalTime.of(8, 0));
        rule.setCheckInEndTime(LocalTime.of(10, 0));
        rule.setCheckOutStartTime(LocalTime.of(17, 0));
        rule.setCheckOutEndTime(LocalTime.of(21, 0));
        rule.setEnabled(1);
        attendanceRuleMapper.insert(rule);
        return rule;
    }

    private void validateLocation(AttendanceRule rule, AttendanceLocationDTO location) {
        if (location == null || location.getLongitude() == null || location.getLatitude() == null) {
            throw new IllegalArgumentException("请先授权定位后再打卡");
        }
        double distance = distanceMeters(
                rule.getLatitude().doubleValue(),
                rule.getLongitude().doubleValue(),
                location.getLatitude(),
                location.getLongitude());
        if (distance > rule.getAllowedDistanceMeters()) {
            BigDecimal shownDistance = BigDecimal.valueOf(distance).setScale(0, RoundingMode.HALF_UP);
            throw new IllegalArgumentException("当前位置不在签到范围内，距离签到点约 " + shownDistance + " 米");
        }
    }

    private void validateCheckInTime(AttendanceRule rule, LocalTime now) {
        if (now.isBefore(rule.getCheckInStartTime()) || now.isAfter(rule.getCheckInEndTime())) {
            throw new IllegalArgumentException("当前不在允许签到时段，请在 " + rule.getCheckInStartTime() + " - " + rule.getCheckInEndTime() + " 之间签到");
        }
    }

    private void validateCheckOutTime(AttendanceRule rule, LocalTime now) {
        if (now.isBefore(rule.getCheckOutStartTime()) || now.isAfter(rule.getCheckOutEndTime())) {
            throw new IllegalArgumentException("当前不在允许签退时段，请在 " + rule.getCheckOutStartTime() + " - " + rule.getCheckOutEndTime() + " 之间签退");
        }
    }

    private void validateRuleWindow(AttendanceRule rule) {
        if (rule.getCheckInStartTime() == null || rule.getCheckInEndTime() == null
                || rule.getCheckOutStartTime() == null || rule.getCheckOutEndTime() == null) {
            throw new IllegalArgumentException("请完整配置签到签退时间窗");
        }
        if (rule.getCheckInStartTime().isAfter(rule.getCheckInEndTime())) {
            throw new IllegalArgumentException("签到开始时间必须早于签到结束时间");
        }
        if (rule.getCheckOutStartTime().isAfter(rule.getCheckOutEndTime())) {
            throw new IllegalArgumentException("签退开始时间必须早于签退结束时间");
        }
        if (rule.getWorkStartTime() != null && rule.getWorkEndTime() != null && rule.getWorkStartTime().isAfter(rule.getWorkEndTime())) {
            throw new IllegalArgumentException("上班时间必须早于下班时间");
        }
    }

    private double distanceMeters(double lat1, double lng1, double lat2, double lng2) {
        double earthRadius = 6371000;
        double latDistance = Math.toRadians(lat2 - lat1);
        double lngDistance = Math.toRadians(lng2 - lng1);
        double a = Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(lngDistance / 2) * Math.sin(lngDistance / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadius * c;
    }

    private void cacheCheckIn(String employeeId, LocalDateTime time) {
        redisTemplate.opsForValue().set("attendance:check-in:" + employeeId + ":" + LocalDate.now(), time.toString(), Duration.ofDays(1));
    }

    private List<Attendance> pageByMonth(String month) {
        LocalDate start = DateUtil.monthStart(month);
        LocalDate end = DateUtil.nextMonthStart(month);
        return enrichEmployeeInfo(attendanceMapper.selectList(new LambdaQueryWrapper<Attendance>()
                .ge(Attendance::getAttendanceDate, start)
                .lt(Attendance::getAttendanceDate, end)));
    }

    private long safePage(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    private long safeSize(Integer size) {
        return size == null || size < 1 ? 10 : Math.min(size, 100);
    }

    private void evictAttendanceCaches(String employeeId) {
        cacheService.evict("attendance:today:" + employeeId, "attendance:leaves:" + employeeId);
        cacheService.evictByPrefix("attendance:records:" + employeeId + ":");
        cacheService.evictByPrefix("attendance:hours:" + employeeId + ":");
        cacheService.evictByPrefix("attendance:page:");
        cacheService.evictByPrefix("attendance:stats:");
        cacheService.evictByPrefix("attendance:today-count:");
        cacheService.evict("attendance:pending-leave-count");
        cacheService.evictByPrefix("dashboard:");
    }

    private void evictAttendanceRuleCaches() {
        cacheService.evict("attendance:rule:active");
        cacheService.evictByPrefix("dashboard:");
    }

    private String value(String text) {
        return StringUtils.hasText(text) ? text : "_";
    }

    private Map<String, Object> attendancePayload(Attendance attendance) {
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        if (attendance == null) {
            return payload;
        }
        payload.put("id", attendance.getId());
        payload.put("employeeId", attendance.getEmployeeId());
        payload.put("attendanceDate", attendance.getAttendanceDate());
        payload.put("status", attendance.getStatus());
        payload.put("leaveType", attendance.getLeaveType());
        payload.put("leaveStatus", attendance.getLeaveStatus());
        payload.put("checkInTime", attendance.getCheckInTime());
        payload.put("checkOutTime", attendance.getCheckOutTime());
        return payload;
    }

    private Map<String, Object> rulePayload(AttendanceRule rule) {
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        if (rule == null) {
            return payload;
        }
        payload.put("id", rule.getId());
        payload.put("locationName", rule.getLocationName());
        payload.put("allowedDistanceMeters", rule.getAllowedDistanceMeters());
        payload.put("workStartTime", rule.getWorkStartTime());
        payload.put("workEndTime", rule.getWorkEndTime());
        payload.put("checkInStartTime", rule.getCheckInStartTime());
        payload.put("checkInEndTime", rule.getCheckInEndTime());
        payload.put("checkOutStartTime", rule.getCheckOutStartTime());
        payload.put("checkOutEndTime", rule.getCheckOutEndTime());
        return payload;
    }

    private List<Attendance> enrichEmployeeInfo(List<Attendance> rows) {
        if (rows == null || rows.isEmpty()) {
            return rows;
        }
        Map<String, Employee> employeeMap = new LinkedHashMap<String, Employee>();
        for (Employee employee : employeeMapper.selectList(new LambdaQueryWrapper<Employee>())) {
            employeeMap.put(employee.getEmployeeId(), employee);
        }
        for (Attendance row : rows) {
            Employee employee = employeeMap.get(row.getEmployeeId());
            if (employee != null) {
                row.setEmployeeName(employee.getName());
                row.setEmployeeDepartment(employee.getDepartment());
                row.setEmployeePosition(employee.getPosition());
            }
        }
        return rows;
    }

    private Page<Attendance> enrichEmployeeInfo(Page<Attendance> page) {
        if (page == null) {
            return null;
        }
        enrichEmployeeInfo(page.getRecords());
        return page;
    }
}

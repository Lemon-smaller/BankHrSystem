package com.bank.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bank.hr.dto.ChartDataVO;
import com.bank.hr.dto.PageQueryDTO;
import com.bank.hr.dto.PerformanceFormDTO;
import com.bank.hr.entity.Employee;
import com.bank.hr.entity.Performance;
import com.bank.hr.mapper.EmployeeMapper;
import com.bank.hr.mapper.PerformanceMapper;
import com.bank.hr.util.DateUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PerformanceService {
    private static final Duration PAGE_CACHE_TTL = Duration.ofMinutes(10);
    private static final Duration QUERY_CACHE_TTL = Duration.ofMinutes(15);

    private final EmployeeMapper employeeMapper;
    private final PerformanceMapper performanceMapper;
    private final RedisCacheService cacheService;

    public PerformanceService(EmployeeMapper employeeMapper,
                              PerformanceMapper performanceMapper,
                              RedisCacheService cacheService) {
        this.employeeMapper = employeeMapper;
        this.performanceMapper = performanceMapper;
        this.cacheService = cacheService;
    }

    public Page<Performance> page(PageQueryDTO query) {
        final String key = "performance:page:" + safePage(query.getPage()) + ":" + safeSize(query.getSize())
                + ":" + value(query.getKeyword()) + ":" + value(query.getMonth());
        return cacheService.getOrLoad(key, PAGE_CACHE_TTL, () -> {
            Page<Performance> page = new Page<Performance>(safePage(query.getPage()), safeSize(query.getSize()));
            LambdaQueryWrapper<Performance> wrapper = new LambdaQueryWrapper<Performance>()
                    .eq(StringUtils.hasText(query.getKeyword()), Performance::getEmployeeId, query.getKeyword())
                    .eq(StringUtils.hasText(query.getMonth()), Performance::getRecordMonth, query.getMonth())
                    .orderByDesc(Performance::getRecordMonth)
                    .orderByAsc(Performance::getEmployeeId);
            return enrichEmployeeInfo(performanceMapper.selectPage(page, wrapper));
        });
    }

    public List<Performance> myRecords(String employeeId) {
        return cacheService.getOrLoad("performance:my:" + employeeId, QUERY_CACHE_TTL, () ->
                enrichEmployeeInfo(performanceMapper.selectList(new LambdaQueryWrapper<Performance>()
                        .eq(Performance::getEmployeeId, employeeId)
                        .orderByDesc(Performance::getRecordMonth)
                        .last("limit 6"))));
    }

    @Transactional(rollbackFor = Exception.class)
    public Performance save(PerformanceFormDTO dto) {
        Performance performance = new Performance();
        performance.setId(dto.getId());
        performance.setEmployeeId(dto.getEmployeeId());
        performance.setRecordMonth(dto.getRecordMonth());
        performance.setKpiScore(dto.getKpiScore());
        performance.setSalesAmount(dto.getSalesAmount() == null ? BigDecimal.ZERO : dto.getSalesAmount());
        performance.setComplaintCount(dto.getComplaintCount() == null ? 0 : dto.getComplaintCount());
        if (performance.getId() == null) {
            performanceMapper.insert(performance);
        } else {
            performanceMapper.updateById(performance);
        }
        evictPerformanceCaches(performance.getEmployeeId());
        return performance;
    }

    public void delete(Long id) {
        Performance performance = performanceMapper.selectById(id);
        performanceMapper.deleteById(id);
        if (performance != null) {
            evictPerformanceCaches(performance.getEmployeeId());
        }
    }

    public List<ChartDataVO> monthlyAverageTrend() {
        return cacheService.getOrLoad("performance:trend:6m", QUERY_CACHE_TTL, () -> {
            LocalDate month = LocalDate.now().withDayOfMonth(1).minusMonths(5);
            List<ChartDataVO> result = new ArrayList<ChartDataVO>();
            for (int i = 0; i < 6; i++) {
                String current = month.plusMonths(i).format(DateUtil.MONTH_FORMATTER);
                List<Performance> records = performanceMapper.selectList(new LambdaQueryWrapper<Performance>()
                        .eq(Performance::getRecordMonth, current));
                result.add(new ChartDataVO(current, averageKpi(records)));
            }
            return result;
        });
    }

    public List<ChartDataVO> scoreDistribution(String month) {
        return cacheService.getOrLoad("performance:distribution:" + value(month), QUERY_CACHE_TTL, () -> {
            List<Performance> records = performanceMapper.selectList(new LambdaQueryWrapper<Performance>()
                    .eq(StringUtils.hasText(month), Performance::getRecordMonth, month));
            Map<String, BigDecimal> buckets = new LinkedHashMap<String, BigDecimal>();
            buckets.put("60以下", BigDecimal.ZERO);
            buckets.put("60-69", BigDecimal.ZERO);
            buckets.put("70-79", BigDecimal.ZERO);
            buckets.put("80-89", BigDecimal.ZERO);
            buckets.put("90以上", BigDecimal.ZERO);
            for (Performance record : records) {
                int score = record.getKpiScore() == null ? 0 : record.getKpiScore();
                if (score < 60) {
                    buckets.put("60以下", buckets.get("60以下").add(BigDecimal.ONE));
                } else if (score < 70) {
                    buckets.put("60-69", buckets.get("60-69").add(BigDecimal.ONE));
                } else if (score < 80) {
                    buckets.put("70-79", buckets.get("70-79").add(BigDecimal.ONE));
                } else if (score < 90) {
                    buckets.put("80-89", buckets.get("80-89").add(BigDecimal.ONE));
                } else {
                    buckets.put("90以上", buckets.get("90以上").add(BigDecimal.ONE));
                }
            }
            List<ChartDataVO> result = new ArrayList<ChartDataVO>();
            for (Map.Entry<String, BigDecimal> entry : buckets.entrySet()) {
                result.add(new ChartDataVO(entry.getKey(), entry.getValue()));
            }
            return result;
        });
    }

    public BigDecimal currentAverageKpi() {
        final String currentMonth = LocalDate.now().format(DateUtil.MONTH_FORMATTER);
        return cacheService.getOrLoad("performance:average:" + currentMonth, QUERY_CACHE_TTL, () -> {
            List<Performance> records = performanceMapper.selectList(new LambdaQueryWrapper<Performance>()
                    .eq(Performance::getRecordMonth, currentMonth));
            return averageKpi(records);
        }, BigDecimal.class);
    }

    private BigDecimal averageKpi(List<Performance> records) {
        if (records == null || records.isEmpty()) {
            return BigDecimal.ZERO;
        }
        int total = 0;
        for (Performance record : records) {
            total += record.getKpiScore() == null ? 0 : record.getKpiScore();
        }
        return BigDecimal.valueOf(total).divide(BigDecimal.valueOf(records.size()), 2, RoundingMode.HALF_UP);
    }

    private List<Performance> enrichEmployeeInfo(List<Performance> rows) {
        if (rows == null || rows.isEmpty()) {
            return rows;
        }
        Map<String, Employee> employeeMap = new LinkedHashMap<String, Employee>();
        for (Employee employee : employeeMapper.selectList(new LambdaQueryWrapper<Employee>())) {
            employeeMap.put(employee.getEmployeeId(), employee);
        }
        for (Performance row : rows) {
            Employee employee = employeeMap.get(row.getEmployeeId());
            if (employee != null) {
                row.setEmployeeName(employee.getName());
                row.setEmployeeDepartment(employee.getDepartment());
                row.setEmployeePosition(employee.getPosition());
            }
        }
        return rows;
    }

    private Page<Performance> enrichEmployeeInfo(Page<Performance> page) {
        if (page == null) {
            return null;
        }
        enrichEmployeeInfo(page.getRecords());
        return page;
    }

    private long safePage(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    private long safeSize(Integer size) {
        return size == null || size < 1 ? 10 : Math.min(size, 100);
    }

    private void evictPerformanceCaches(String employeeId) {
        cacheService.evictByPrefix("performance:page:");
        cacheService.evict("performance:my:" + employeeId);
        cacheService.evictByPrefix("performance:trend:");
        cacheService.evictByPrefix("performance:distribution:");
        cacheService.evictByPrefix("performance:average:");
        cacheService.evictByPrefix("dashboard:");
    }

    private String value(String text) {
        return StringUtils.hasText(text) ? text : "_";
    }
}

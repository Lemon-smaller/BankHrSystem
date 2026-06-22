package com.bank.hr.service;

import com.bank.hr.dto.NotificationMessage;
import com.bank.hr.dto.LivePerformanceEvent;
import com.bank.hr.dto.LivePerformanceSnapshot;
import com.bank.hr.entity.Attendance;
import com.bank.hr.entity.AttendanceRule;
import com.bank.hr.entity.Employee;
import com.bank.hr.mapper.EmployeeMapper;
import com.bank.hr.websocket.NotificationWebSocketHandler;
import org.springframework.stereotype.Service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class NotificationService {
    private final NotificationWebSocketHandler webSocketHandler;
    private final EmployeeMapper employeeMapper;

    public NotificationService(NotificationWebSocketHandler webSocketHandler,
                               EmployeeMapper employeeMapper) {
        this.webSocketHandler = webSocketHandler;
        this.employeeMapper = employeeMapper;
    }

    public void notifyAdminLeaveCreated(Attendance attendance) {
        Employee employee = employeeMapper.selectOne(new LambdaQueryWrapper<Employee>()
                .eq(Employee::getEmployeeId, attendance.getEmployeeId())
                .last("limit 1"));
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("attendanceId", attendance.getId());
        payload.put("employeeId", attendance.getEmployeeId());
        payload.put("employeeName", employee == null ? null : employee.getName());
        payload.put("attendanceDate", attendance.getAttendanceDate());
        payload.put("leaveType", attendance.getLeaveType());
        payload.put("leaveReason", attendance.getLeaveReason());
        webSocketHandler.sendToRole("ADMIN", createMessage(
                "LEAVE_CREATED",
                "New leave request",
                attendance.getEmployeeId() + " submitted a leave request.",
                "ADMIN",
                null,
                payload
        ));
    }

    public void notifyEmployeeLeaveReviewed(Attendance attendance, boolean approved) {
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("attendanceId", attendance.getId());
        payload.put("attendanceDate", attendance.getAttendanceDate());
        payload.put("leaveStatus", attendance.getLeaveStatus());
        payload.put("approved", approved);
        webSocketHandler.sendToEmployee(attendance.getEmployeeId(), createMessage(
                approved ? "LEAVE_APPROVED" : "LEAVE_REJECTED",
                approved ? "Leave approved" : "Leave rejected",
                approved ? "Your leave request has been approved." : "Your leave request has been rejected.",
                null,
                attendance.getEmployeeId(),
                payload
        ));
    }

    public void notifyEmployeesRuleUpdated(AttendanceRule rule) {
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("ruleId", rule.getId());
        payload.put("locationName", rule.getLocationName());
        payload.put("checkInStartTime", rule.getCheckInStartTime());
        payload.put("checkInEndTime", rule.getCheckInEndTime());
        payload.put("checkOutStartTime", rule.getCheckOutStartTime());
        payload.put("checkOutEndTime", rule.getCheckOutEndTime());
        NotificationMessage message = createMessage(
                "ATTENDANCE_RULE_UPDATED",
                "Attendance rule updated",
                "Attendance rule has been updated. Please check the latest sign-in window.",
                "EMPLOYEE",
                null,
                payload
        );
        webSocketHandler.sendToRole("EMPLOYEE", message);
        webSocketHandler.sendToRole("ADMIN", message);
    }

    public void notifyAdminPerformanceStreamUpdated(LivePerformanceSnapshot snapshot) {
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("snapshot", snapshot);
        webSocketHandler.sendToRole("ADMIN", createMessage(
                "PERFORMANCE_STREAM_UPDATED",
                "Performance stream updated",
                "Live performance stream has new Flink output.",
                "ADMIN",
                null,
                payload
        ));
    }

    public void notifyAdminPerformanceEventReceived(LivePerformanceEvent event) {
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("event", event);
        webSocketHandler.sendToRole("ADMIN", createMessage(
                "PERFORMANCE_EVENT_RECEIVED",
                "Performance event received",
                "Kafka event received.",
                "ADMIN",
                null,
                payload
        ));
    }

    private NotificationMessage createMessage(String type,
                                              String title,
                                              String content,
                                              String targetRole,
                                              String targetEmployeeId,
                                              Map<String, Object> payload) {
        NotificationMessage message = new NotificationMessage();
        message.setType(type);
        message.setTitle(title);
        message.setContent(content);
        message.setTargetRole(targetRole);
        message.setTargetEmployeeId(targetEmployeeId);
        message.setTimestamp(LocalDateTime.now());
        message.setPayload(payload);
        return message;
    }
}

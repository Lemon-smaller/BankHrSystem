package com.bank.hr.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.time.LocalDate;

@Data
public class AttendanceDTO {
    private Long id;
    private String employeeId;
    private LocalDate startDate;
    private LocalDate endDate;
    private String leaveType;
    private String leaveReason;
    private String status;
    private Integer leaveStatus;
    private LocalDateTime checkInTime;
    private LocalDateTime checkOutTime;
}

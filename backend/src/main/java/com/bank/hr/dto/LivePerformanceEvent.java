package com.bank.hr.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class LivePerformanceEvent {
    private String employeeId;
    private String employeeName;
    private String department;
    private Integer kpiScore;
    private Double salesAmount;
    private Integer complaintCount;
    private Integer dealCount;
    private LocalDateTime eventTime;
}

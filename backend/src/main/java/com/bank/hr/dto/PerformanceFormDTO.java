package com.bank.hr.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class PerformanceFormDTO {
    private Long id;
    private String employeeId;
    private String recordMonth;
    private Integer kpiScore;
    private BigDecimal salesAmount;
    private Integer complaintCount;
}

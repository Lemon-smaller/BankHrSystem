package com.bank.hr.dto;

import lombok.Data;

import java.time.LocalTime;

@Data
public class AttendanceRuleDTO {
    private Long id;
    private String locationName;
    private Double longitude;
    private Double latitude;
    private Integer allowedDistanceMeters;
    private LocalTime workStartTime;
    private LocalTime workEndTime;
    private LocalTime checkInStartTime;
    private LocalTime checkInEndTime;
    private LocalTime checkOutStartTime;
    private LocalTime checkOutEndTime;
    private Integer enabled;
}

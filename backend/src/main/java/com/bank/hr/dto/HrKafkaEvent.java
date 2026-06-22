package com.bank.hr.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

@Data
public class HrKafkaEvent {
    private String eventId;
    private String eventType;
    private String employeeId;
    private String operatorId;
    private LocalDateTime eventTime;
    private Map<String, Object> payload;
}

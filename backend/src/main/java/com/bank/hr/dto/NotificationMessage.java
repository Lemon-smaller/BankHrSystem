package com.bank.hr.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

@Data
public class NotificationMessage {
    private String type;
    private String title;
    private String content;
    private String targetRole;
    private String targetEmployeeId;
    private LocalDateTime timestamp;
    private Map<String, Object> payload;
}

package com.bank.hr.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
public class LivePerformanceSnapshot {
    private String streamName;
    private String status;
    private String topic;
    private String windowLabel;
    private LocalDateTime lastEventTime;
    private Long totalEvents;
    private Double totalSales;
    private Double averageKpi;
    private Long riskEvents;
    private String topCloser;
    private Double topCloserSales;
    private List<Map<String, Object>> trend;
    private List<Map<String, Object>> leaderboard;
    private List<Map<String, Object>> latestEvents;
}

package com.bank.hr.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class DashboardVO {
    private long employeeTotal;
    private long activeEmployeeTotal;
    private long todayAttendanceTotal;
    private long pendingLeaveTotal;
    private long alertTotal;
    private double averageKpi;
    private List<ChartDataVO> departmentDistribution;
    private List<ChartDataVO> attendanceChart;
    private List<ChartDataVO> performanceChart;
    private List<Map<String, Object>> recentAlerts;
}

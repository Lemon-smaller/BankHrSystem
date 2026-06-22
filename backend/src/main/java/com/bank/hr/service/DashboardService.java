package com.bank.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.bank.hr.dto.ChartDataVO;
import com.bank.hr.dto.DashboardVO;
import com.bank.hr.entity.Alert;
import com.bank.hr.entity.Employee;
import com.bank.hr.mapper.EmployeeMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {
    private static final Duration DASHBOARD_CACHE_TTL = Duration.ofMinutes(5);
    private static final String UNASSIGNED_DEPARTMENT = "\u672a\u5206\u914d";

    private final EmployeeMapper employeeMapper;
    private final AttendanceService attendanceService;
    private final PerformanceService performanceService;
    private final AlertService alertService;
    private final RedisCacheService cacheService;

    public DashboardService(EmployeeMapper employeeMapper,
                            AttendanceService attendanceService,
                            PerformanceService performanceService,
                            AlertService alertService,
                            RedisCacheService cacheService) {
        this.employeeMapper = employeeMapper;
        this.attendanceService = attendanceService;
        this.performanceService = performanceService;
        this.alertService = alertService;
        this.cacheService = cacheService;
    }

    public DashboardVO overview() {
        DashboardVO vo = new DashboardVO();
        vo.setEmployeeTotal(employeeMapper.selectCount(new LambdaQueryWrapper<Employee>()));
        vo.setActiveEmployeeTotal(employeeMapper.selectCount(new LambdaQueryWrapper<Employee>().eq(Employee::getStatus, 1)));
        vo.setTodayAttendanceTotal(attendanceService.todayAttendanceCount());
        vo.setPendingLeaveTotal(attendanceService.pendingLeaveCount());
        vo.setAlertTotal(alertService.openCount());
        vo.setAverageKpi(performanceService.currentAverageKpi().doubleValue());
        vo.setDepartmentDistribution(departmentDistribution());
        vo.setAttendanceChart(attendanceService.statusStats(null));
        vo.setPerformanceChart(performanceService.monthlyAverageTrend());
        vo.setRecentAlerts(recentAlerts());
        return vo;
    }

    public List<ChartDataVO> departmentDistribution() {
        return cacheService.getOrLoad("dashboard:department-distribution", DASHBOARD_CACHE_TTL, () -> {
            List<Employee> employees = employeeMapper.selectList(new LambdaQueryWrapper<Employee>());
            Map<String, BigDecimal> stats = new LinkedHashMap<String, BigDecimal>();
            for (Employee employee : employees) {
                String dept = departmentName(employee);
                stats.put(dept, stats.containsKey(dept) ? stats.get(dept).add(BigDecimal.ONE) : BigDecimal.ONE);
            }
            List<ChartDataVO> result = new ArrayList<ChartDataVO>();
            for (Map.Entry<String, BigDecimal> entry : stats.entrySet()) {
                result.add(new ChartDataVO(entry.getKey(), entry.getValue()));
            }
            return result;
        });
    }

    public List<Map<String, Object>> collaborationGraph() {
        return cacheService.getOrLoad("dashboard:collaboration-graph", DASHBOARD_CACHE_TTL, () -> {
            List<Employee> employees = employeeMapper.selectList(new LambdaQueryWrapper<Employee>()
                    .eq(Employee::getStatus, 1)
                    .last("limit 50"));

            List<Map<String, Object>> nodes = new ArrayList<Map<String, Object>>();
            List<Map<String, Object>> links = new ArrayList<Map<String, Object>>();
            Map<String, List<Employee>> departmentGroups = new LinkedHashMap<String, List<Employee>>();
            for (Employee employee : employees) {
                String dept = departmentName(employee);
                if (!departmentGroups.containsKey(dept)) {
                    departmentGroups.put(dept, new ArrayList<Employee>());
                }
                departmentGroups.get(dept).add(employee);
            }

            for (Map.Entry<String, List<Employee>> entry : departmentGroups.entrySet()) {
                String dept = entry.getKey();
                List<Employee> deptEmployees = entry.getValue();
                for (Employee employee : deptEmployees) {
                    Map<String, Object> node = new LinkedHashMap<String, Object>();
                    node.put("id", employee.getEmployeeId());
                    node.put("name", employee.getName());
                    node.put("category", dept);
                    node.put("symbolSize", symbolSize(employee));
                    nodes.add(node);
                }
            }

            for (List<Employee> deptEmployees : departmentGroups.values()) {
                if (deptEmployees.size() < 2) {
                    continue;
                }
                for (int i = 0; i < deptEmployees.size(); i++) {
                    for (int j = i + 1; j < deptEmployees.size(); j++) {
                        Map<String, Object> link = new LinkedHashMap<String, Object>();
                        link.put("source", deptEmployees.get(i).getEmployeeId());
                        link.put("target", deptEmployees.get(j).getEmployeeId());
                        link.put("value", collaborationWeight(deptEmployees.get(i), deptEmployees.get(j)));
                        links.add(link);
                    }
                }
            }

            List<Map<String, Object>> graph = new ArrayList<Map<String, Object>>();
            Map<String, Object> nodeWrapper = new LinkedHashMap<String, Object>();
            nodeWrapper.put("name", "nodes");
            nodeWrapper.put("data", nodes);
            graph.add(nodeWrapper);

            Map<String, Object> linkWrapper = new LinkedHashMap<String, Object>();
            linkWrapper.put("name", "links");
            linkWrapper.put("data", links);
            graph.add(linkWrapper);
            return graph;
        });
    }

    private List<Map<String, Object>> recentAlerts() {
        List<Alert> alerts = alertService.recent();
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (Alert alert : alerts) {
            Map<String, Object> row = new LinkedHashMap<String, Object>();
            row.put("id", alert.getId());
            row.put("employeeId", alert.getEmployeeId());
            row.put("type", alert.getAlertType());
            row.put("level", alert.getAlertLevel());
            row.put("description", alert.getDescription());
            row.put("createTime", alert.getCreateTime());
            row.put("handled", alert.getHandled());
            result.add(row);
        }
        return result;
    }

    private String departmentName(Employee employee) {
        return employee.getDepartment() == null || employee.getDepartment().trim().isEmpty()
                ? UNASSIGNED_DEPARTMENT
                : employee.getDepartment();
    }

    private int symbolSize(Employee employee) {
        if (employee.getRole() == null) {
            return 24;
        }
        if (employee.getRole() == 2) {
            return 40;
        }
        if (employee.getRole() == 1) {
            return 32;
        }
        return 24;
    }

    private int collaborationWeight(Employee first, Employee second) {
        Integer firstRole = first.getRole();
        Integer secondRole = second.getRole();
        if (Integer.valueOf(2).equals(firstRole) || Integer.valueOf(2).equals(secondRole)) {
            return 3;
        }
        if (Integer.valueOf(1).equals(firstRole) || Integer.valueOf(1).equals(secondRole)) {
            return 2;
        }
        return 1;
    }
}

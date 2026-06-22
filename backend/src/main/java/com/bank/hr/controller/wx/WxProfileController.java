package com.bank.hr.controller.wx;

import com.bank.hr.entity.Alert;
import com.bank.hr.entity.Employee;
import com.bank.hr.entity.Performance;
import com.bank.hr.entity.Training;
import com.bank.hr.security.SecurityUtil;
import com.bank.hr.service.AlertService;
import com.bank.hr.service.EmployeeService;
import com.bank.hr.service.PerformanceService;
import com.bank.hr.service.TrainingService;
import com.bank.hr.util.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/wx-api")
public class WxProfileController {
    private final EmployeeService employeeService;
    private final PerformanceService performanceService;
    private final TrainingService trainingService;
    private final AlertService alertService;

    public WxProfileController(EmployeeService employeeService,
                               PerformanceService performanceService,
                               TrainingService trainingService,
                               AlertService alertService) {
        this.employeeService = employeeService;
        this.performanceService = performanceService;
        this.trainingService = trainingService;
        this.alertService = alertService;
    }

    @GetMapping("/employee/profile")
    public Result<Employee> profile() {
        return Result.ok(employeeService.getByEmployeeId(currentEmployeeId()));
    }

    @GetMapping("/performance/my")
    public Result<List<Performance>> myPerformance() {
        return Result.ok(performanceService.myRecords(currentEmployeeId()));
    }

    @GetMapping("/training/my")
    public Result<List<Training>> myTraining() {
        return Result.ok(trainingService.myRecords(currentEmployeeId()));
    }

    @GetMapping("/alert/my")
    public Result<List<Alert>> myAlerts() {
        return Result.ok(alertService.myAlerts(currentEmployeeId()));
    }

    private String currentEmployeeId() {
        String employeeId = SecurityUtil.currentEmployeeId();
        if (employeeId == null) {
            throw new IllegalArgumentException("未登录");
        }
        return employeeId;
    }
}

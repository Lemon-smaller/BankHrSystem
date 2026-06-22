package com.bank.hr.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bank.hr.dto.AttendanceDTO;
import com.bank.hr.dto.AttendanceRuleDTO;
import com.bank.hr.dto.ChartDataVO;
import com.bank.hr.dto.PageQueryDTO;
import com.bank.hr.entity.Attendance;
import com.bank.hr.entity.AttendanceRule;
import com.bank.hr.service.AttendanceService;
import com.bank.hr.util.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin-api")
public class AdminAttendanceController {
    private final AttendanceService attendanceService;

    public AdminAttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @GetMapping("/attendance/list")
    public Result<Page<Attendance>> page(PageQueryDTO query) {
        return Result.ok(attendanceService.page(query));
    }

    @GetMapping("/attendance/stats")
    public Result<List<ChartDataVO>> stats(@RequestParam(required = false) String month) {
        return Result.ok(attendanceService.statusStats(month));
    }

    @GetMapping("/attendance/rule")
    public Result<AttendanceRule> rule() {
        return Result.ok(attendanceService.rule());
    }

    @PutMapping("/attendance/rule")
    public Result<AttendanceRule> updateRule(@RequestBody AttendanceRuleDTO dto) {
        return Result.ok(attendanceService.updateRule(dto));
    }

    @PutMapping("/attendance/{id}")
    public Result<Attendance> update(@PathVariable Long id, @RequestBody AttendanceDTO dto) {
        return Result.ok(attendanceService.updateStatus(id, dto));
    }

    @PutMapping("/leave/{id}/approve")
    public Result<Attendance> approveLeave(@PathVariable Long id, @RequestParam(defaultValue = "true") Boolean approved) {
        return Result.ok(attendanceService.approveLeave(id, approved));
    }
}

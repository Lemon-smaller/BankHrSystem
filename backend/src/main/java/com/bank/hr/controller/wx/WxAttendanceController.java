package com.bank.hr.controller.wx;

import com.bank.hr.dto.AttendanceLocationDTO;
import com.bank.hr.entity.Attendance;
import com.bank.hr.entity.AttendanceRule;
import com.bank.hr.security.SecurityUtil;
import com.bank.hr.service.AttendanceService;
import com.bank.hr.util.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/wx-api/attendance")
public class WxAttendanceController {
    private final AttendanceService attendanceService;

    public WxAttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @GetMapping("/today")
    public Result<Attendance> today() {
        return Result.ok(attendanceService.today(currentEmployeeId()));
    }

    @GetMapping("/rule")
    public Result<AttendanceRule> rule() {
        return Result.ok(attendanceService.rule());
    }

    @PostMapping("/check-in")
    public Result<Attendance> checkIn(@RequestBody AttendanceLocationDTO location) {
        return Result.ok(attendanceService.checkIn(currentEmployeeId(), location));
    }

    @PostMapping("/check-out")
    public Result<Attendance> checkOut(@RequestBody AttendanceLocationDTO location) {
        return Result.ok(attendanceService.checkOut(currentEmployeeId(), location));
    }

    @GetMapping("/my-records")
    public Result<List<Attendance>> myRecords(@RequestParam(required = false) String month) {
        return Result.ok(attendanceService.myRecords(currentEmployeeId(), month));
    }

    @GetMapping("/work-hours")
    public Result<List<Map<String, Object>>> workHours(@RequestParam(required = false) String month) {
        return Result.ok(attendanceService.workHours(currentEmployeeId(), month));
    }

    private String currentEmployeeId() {
        String employeeId = SecurityUtil.currentEmployeeId();
        if (employeeId == null) {
            throw new IllegalArgumentException("未登录");
        }
        return employeeId;
    }
}

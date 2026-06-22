package com.bank.hr.controller.wx;

import com.bank.hr.dto.AttendanceDTO;
import com.bank.hr.entity.Attendance;
import com.bank.hr.security.SecurityUtil;
import com.bank.hr.service.AttendanceService;
import com.bank.hr.util.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/wx-api/leave")
public class WxLeaveController {
    private final AttendanceService attendanceService;

    public WxLeaveController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    @PostMapping("/apply")
    public Result<Attendance> apply(@RequestBody AttendanceDTO dto) {
        return Result.ok(attendanceService.applyLeave(currentEmployeeId(), dto));
    }

    @GetMapping("/my-leaves")
    public Result<List<Attendance>> myLeaves() {
        return Result.ok(attendanceService.myLeaves(currentEmployeeId()));
    }

    private String currentEmployeeId() {
        String employeeId = SecurityUtil.currentEmployeeId();
        if (employeeId == null) {
            throw new IllegalArgumentException("未登录");
        }
        return employeeId;
    }
}

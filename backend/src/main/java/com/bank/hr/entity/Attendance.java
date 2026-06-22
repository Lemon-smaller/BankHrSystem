package com.bank.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("t_attendance")
public class Attendance {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String employeeId;
    private LocalDate attendanceDate;
    private LocalDateTime checkInTime;
    private LocalDateTime checkOutTime;
    private BigDecimal checkInLongitude;
    private BigDecimal checkInLatitude;
    private BigDecimal checkOutLongitude;
    private BigDecimal checkOutLatitude;
    private String status;
    private String leaveType;
    private String leaveReason;
    private Integer leaveStatus;
    @TableField(exist = false)
    private String employeeName;
    @TableField(exist = false)
    private String employeeDepartment;
    @TableField(exist = false)
    private String employeePosition;
}

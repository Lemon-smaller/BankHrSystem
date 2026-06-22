package com.bank.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalTime;

@Data
@TableName("t_attendance_rule")
public class AttendanceRule {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String locationName;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private Integer allowedDistanceMeters;
    private LocalTime workStartTime;
    private LocalTime workEndTime;
    private LocalTime checkInStartTime;
    private LocalTime checkInEndTime;
    private LocalTime checkOutStartTime;
    private LocalTime checkOutEndTime;
    private Integer enabled;
}

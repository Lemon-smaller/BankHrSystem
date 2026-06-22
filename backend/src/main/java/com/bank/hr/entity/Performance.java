package com.bank.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("t_performance")
public class Performance {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String employeeId;
    private String recordMonth;
    private Integer kpiScore;
    private BigDecimal salesAmount;
    private Integer complaintCount;
    @TableField(exist = false)
    private String employeeName;
    @TableField(exist = false)
    private String employeeDepartment;
    @TableField(exist = false)
    private String employeePosition;
}

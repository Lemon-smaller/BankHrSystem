package com.bank.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;

@Data
@TableName("t_training")
public class Training {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String employeeId;
    private String trainingName;
    private LocalDate trainingDate;
    private Integer trainingScore;
    private String trainingType;
}

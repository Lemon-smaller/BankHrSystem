package com.bank.hr.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class TrainingFormDTO {
    private Long id;
    private String employeeId;
    private String trainingName;
    private LocalDate trainingDate;
    private Integer trainingScore;
    private String trainingType;
}

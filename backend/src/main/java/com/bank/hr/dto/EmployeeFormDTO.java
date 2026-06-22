package com.bank.hr.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class EmployeeFormDTO {
    private Long id;
    private String employeeId;
    private String name;
    private String department;
    private String position;
    private LocalDate hireDate;
    private Integer status;
    private String openid;
    private String password;
    private Integer role;
}

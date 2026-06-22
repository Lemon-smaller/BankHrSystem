package com.bank.hr.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class TokenVO {
    private String token;
    private String role;
    private String employeeId;
    private String name;
}

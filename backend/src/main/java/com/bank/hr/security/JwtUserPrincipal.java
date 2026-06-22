package com.bank.hr.security;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class JwtUserPrincipal {
    private String username;
    private String employeeId;
    private String role;
}

package com.bank.hr.dto;

import lombok.Data;

@Data
public class LoginDTO {
    private String username;
    private String password;
    private String code;
}

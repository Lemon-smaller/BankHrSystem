package com.bank.hr.dto;

import lombok.Data;

@Data
public class PageQueryDTO {
    private Integer page = 1;
    private Integer size = 10;
    private String keyword;
    private String department;
    private String month;
    private String status;
}

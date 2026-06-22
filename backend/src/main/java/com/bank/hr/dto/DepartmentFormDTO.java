package com.bank.hr.dto;

import lombok.Data;

@Data
public class DepartmentFormDTO {
    private Long id;
    private String name;
    private String description;
    private Integer sortOrder;
}

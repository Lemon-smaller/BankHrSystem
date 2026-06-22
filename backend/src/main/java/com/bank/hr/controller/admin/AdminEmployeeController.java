package com.bank.hr.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bank.hr.dto.EmployeeFormDTO;
import com.bank.hr.dto.PageQueryDTO;
import com.bank.hr.entity.Employee;
import com.bank.hr.service.EmployeeService;
import com.bank.hr.util.Result;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin-api/employees")
public class AdminEmployeeController {
    private final EmployeeService employeeService;

    public AdminEmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping
    public Result<Page<Employee>> page(PageQueryDTO query) {
        return Result.ok(employeeService.page(query));
    }

    @PostMapping
    public Result<Employee> create(@RequestBody EmployeeFormDTO dto) {
        dto.setId(null);
        return Result.ok(employeeService.save(dto));
    }

    @PutMapping("/{id}")
    public Result<Employee> update(@PathVariable Long id, @RequestBody EmployeeFormDTO dto) {
        dto.setId(id);
        return Result.ok(employeeService.save(dto));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        employeeService.delete(id);
        return Result.ok();
    }
}

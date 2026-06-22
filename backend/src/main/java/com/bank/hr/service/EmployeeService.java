package com.bank.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bank.hr.dto.EmployeeFormDTO;
import com.bank.hr.dto.PageQueryDTO;
import com.bank.hr.entity.Employee;
import com.bank.hr.entity.User;
import com.bank.hr.mapper.EmployeeMapper;
import com.bank.hr.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;

@Service
public class EmployeeService {
    private static final Duration PAGE_CACHE_TTL = Duration.ofMinutes(10);
    private static final Duration DETAIL_CACHE_TTL = Duration.ofMinutes(30);

    private final EmployeeMapper employeeMapper;
    private final UserMapper userMapper;
    private final RedisCacheService cacheService;

    public EmployeeService(EmployeeMapper employeeMapper, UserMapper userMapper, RedisCacheService cacheService) {
        this.employeeMapper = employeeMapper;
        this.userMapper = userMapper;
        this.cacheService = cacheService;
    }

    public Page<Employee> page(PageQueryDTO query) {
        final String key = "employee:page:" + safePage(query.getPage()) + ":" + safeSize(query.getSize())
                + ":" + value(query.getKeyword()) + ":" + value(query.getDepartment());
        return cacheService.getOrLoad(key, PAGE_CACHE_TTL, () -> {
            Page<Employee> page = new Page<Employee>(safePage(query.getPage()), safeSize(query.getSize()));
            boolean hasKeyword = StringUtils.hasText(query.getKeyword());
            LambdaQueryWrapper<Employee> wrapper = new LambdaQueryWrapper<Employee>()
                    .and(hasKeyword, w -> w.like(Employee::getName, query.getKeyword())
                            .or()
                            .like(Employee::getEmployeeId, query.getKeyword()))
                    .eq(StringUtils.hasText(query.getDepartment()), Employee::getDepartment, query.getDepartment())
                    .orderByAsc(Employee::getEmployeeId);
            return employeeMapper.selectPage(page, wrapper);
        });
    }

    public Employee getByEmployeeId(String employeeId) {
        return cacheService.getOrLoad("employee:detail:" + employeeId, DETAIL_CACHE_TTL,
                () -> employeeMapper.selectOne(new LambdaQueryWrapper<Employee>().eq(Employee::getEmployeeId, employeeId)));
    }

    @Transactional(rollbackFor = Exception.class)
    public Employee save(EmployeeFormDTO dto) {
        Employee employee = new Employee();
        employee.setId(dto.getId());
        employee.setEmployeeId(dto.getEmployeeId());
        employee.setName(dto.getName());
        employee.setDepartment(dto.getDepartment());
        employee.setPosition(dto.getPosition());
        employee.setHireDate(dto.getHireDate());
        employee.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        employee.setOpenid(dto.getOpenid());
        employee.setPassword(StringUtils.hasText(dto.getPassword()) ? dto.getPassword() : "123456");
        employee.setRole(dto.getRole() == null ? 1 : dto.getRole());
        if (employee.getId() == null) {
            employeeMapper.insert(employee);
        } else {
            employeeMapper.updateById(employee);
        }
        upsertLoginUser(employee);
        evictEmployeeCaches(employee.getEmployeeId());
        return employee;
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Employee employee = employeeMapper.selectById(id);
        if (employee != null) {
            employeeMapper.deleteById(id);
            userMapper.delete(new LambdaQueryWrapper<User>().eq(User::getEmployeeId, employee.getEmployeeId()));
            evictEmployeeCaches(employee.getEmployeeId());
        }
    }

    private void upsertLoginUser(Employee employee) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getEmployeeId, employee.getEmployeeId()));
        if (user == null) {
            user = new User();
            user.setUsername(employee.getEmployeeId());
            user.setEmployeeId(employee.getEmployeeId());
            user.setEnabled(1);
        }
        user.setPassword(employee.getPassword());
        user.setRole(employee.getRole() != null && employee.getRole() == 2 ? "admin" : "employee");
        if (user.getId() == null) {
            userMapper.insert(user);
        } else {
            userMapper.updateById(user);
        }
    }

    private long safePage(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    private long safeSize(Integer size) {
        return size == null || size < 1 ? 10 : Math.min(size, 100);
    }

    private void evictEmployeeCaches(String employeeId) {
        cacheService.evict("employee:detail:" + employeeId);
        cacheService.evictByPrefix("employee:page:");
        cacheService.evictByPrefix("dashboard:");
    }

    private String value(String text) {
        return StringUtils.hasText(text) ? text : "_";
    }
}

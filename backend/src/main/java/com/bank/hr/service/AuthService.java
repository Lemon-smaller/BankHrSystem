package com.bank.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.bank.hr.dto.LoginDTO;
import com.bank.hr.dto.TokenVO;
import com.bank.hr.entity.Employee;
import com.bank.hr.entity.User;
import com.bank.hr.mapper.EmployeeMapper;
import com.bank.hr.mapper.UserMapper;
import com.bank.hr.security.JwtTokenProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class AuthService {
    private final UserMapper userMapper;
    private final EmployeeMapper employeeMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(UserMapper userMapper,
                       EmployeeMapper employeeMapper,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider) {
        this.userMapper = userMapper;
        this.employeeMapper = employeeMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    public TokenVO adminLogin(LoginDTO dto) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername()));
        if (user == null || user.getEnabled() == null || user.getEnabled() != 1) {
            throw new IllegalArgumentException("账号不存在或已禁用");
        }
        if (!"admin".equals(user.getRole())) {
            throw new IllegalArgumentException("当前账号不是管理员");
        }
        if (!passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new IllegalArgumentException("密码错误");
        }
        String name = user.getUsername();
        if (StringUtils.hasText(user.getEmployeeId())) {
            Employee employee = employeeMapper.selectOne(new LambdaQueryWrapper<Employee>()
                    .eq(Employee::getEmployeeId, user.getEmployeeId()));
            if (employee != null) {
                name = employee.getName();
            }
        }
        String token = jwtTokenProvider.createToken(user.getUsername(), user.getEmployeeId(), user.getRole());
        return new TokenVO(token, user.getRole(), user.getEmployeeId(), name);
    }

    public TokenVO wxLogin(LoginDTO dto) {
        if (!StringUtils.hasText(dto.getUsername())) {
            throw new IllegalArgumentException("请输入员工号");
        }
        if (!StringUtils.hasText(dto.getPassword())) {
            throw new IllegalArgumentException("请输入密码");
        }
        Employee employee = employeeMapper.selectOne(new LambdaQueryWrapper<Employee>()
                .eq(Employee::getEmployeeId, dto.getUsername())
                .last("limit 1"));
        if (employee == null || employee.getStatus() == null || employee.getStatus() != 1) {
            throw new IllegalArgumentException("员工号不存在或已停用");
        }
        if (!dto.getPassword().equals(employee.getPassword())) {
            throw new IllegalArgumentException("密码错误");
        }
        String role = employee.getRole() != null && employee.getRole() == 2 ? "admin" : "employee";
        String token = jwtTokenProvider.createToken(employee.getEmployeeId(), employee.getEmployeeId(), role);
        return new TokenVO(token, role, employee.getEmployeeId(), employee.getName());
    }
}

package com.bank.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.bank.hr.dto.DepartmentFormDTO;
import com.bank.hr.entity.Department;
import com.bank.hr.mapper.DepartmentMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class DepartmentService {
    private final DepartmentMapper departmentMapper;
    private final RedisCacheService cacheService;

    public DepartmentService(DepartmentMapper departmentMapper, RedisCacheService cacheService) {
        this.departmentMapper = departmentMapper;
        this.cacheService = cacheService;
    }

    public List<Department> list() {
        return cacheService.getOrLoad("department:list", java.time.Duration.ofMinutes(30), () ->
                departmentMapper.selectList(new LambdaQueryWrapper<Department>()
                        .orderByAsc(Department::getSortOrder)
                        .orderByAsc(Department::getId)));
    }

    @Transactional(rollbackFor = Exception.class)
    public Department save(DepartmentFormDTO dto) {
        if (!StringUtils.hasText(dto.getName())) {
            throw new IllegalArgumentException("Department name is required");
        }
        Department department = new Department();
        department.setId(dto.getId());
        department.setName(dto.getName().trim());
        department.setDescription(dto.getDescription());
        department.setSortOrder(dto.getSortOrder() == null ? 99 : dto.getSortOrder());
        if (department.getId() == null) {
            departmentMapper.insert(department);
        } else {
            departmentMapper.updateById(department);
        }
        evictCaches();
        return department;
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        departmentMapper.deleteById(id);
        evictCaches();
    }

    private void evictCaches() {
        cacheService.evict("department:list");
        cacheService.evictByPrefix("employee:page:");
        cacheService.evictByPrefix("dashboard:");
    }
}

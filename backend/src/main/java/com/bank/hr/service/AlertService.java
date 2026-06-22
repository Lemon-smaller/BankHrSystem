package com.bank.hr.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bank.hr.dto.PageQueryDTO;
import com.bank.hr.entity.Alert;
import com.bank.hr.mapper.AlertMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AlertService {
    private static final Duration PAGE_CACHE_TTL = Duration.ofMinutes(5);
    private static final Duration QUERY_CACHE_TTL = Duration.ofMinutes(5);

    private final AlertMapper alertMapper;
    private final RedisCacheService cacheService;

    public AlertService(AlertMapper alertMapper, RedisCacheService cacheService) {
        this.alertMapper = alertMapper;
        this.cacheService = cacheService;
    }

    public Page<Alert> page(PageQueryDTO query) {
        final String key = "alert:page:" + safePage(query.getPage()) + ":" + safeSize(query.getSize()) + ":" + value(query.getStatus());
        return cacheService.getOrLoad(key, PAGE_CACHE_TTL, () -> {
            Page<Alert> page = new Page<Alert>(safePage(query.getPage()), safeSize(query.getSize()));
            return alertMapper.selectPage(page, new LambdaQueryWrapper<Alert>()
                    .eq(query.getStatus() != null && !"all".equals(query.getStatus()), Alert::getHandled, "handled".equals(query.getStatus()) ? 1 : 0)
                    .orderByAsc(Alert::getHandled)
                    .orderByDesc(Alert::getCreateTime));
        });
    }

    public List<Alert> myAlerts(String employeeId) {
        return cacheService.getOrLoad("alert:my:" + employeeId, QUERY_CACHE_TTL, () ->
                alertMapper.selectList(new LambdaQueryWrapper<Alert>()
                        .eq(Alert::getEmployeeId, employeeId)
                        .orderByAsc(Alert::getHandled)
                        .orderByDesc(Alert::getCreateTime)));
    }

    public List<Alert> recent() {
        return cacheService.getOrLoad("alert:recent", QUERY_CACHE_TTL, () ->
                alertMapper.selectList(new LambdaQueryWrapper<Alert>()
                        .orderByAsc(Alert::getHandled)
                        .orderByDesc(Alert::getCreateTime)
                        .last("limit 8")));
    }

    @Transactional(rollbackFor = Exception.class)
    public Alert create(String employeeId, String type, String level, String description) {
        Alert alert = new Alert();
        alert.setEmployeeId(employeeId);
        alert.setAlertType(type);
        alert.setAlertLevel(level);
        alert.setDescription(description);
        alert.setCreateTime(LocalDateTime.now());
        alert.setHandled(0);
        alertMapper.insert(alert);
        evictAlertCaches(employeeId);
        return alert;
    }

    @Transactional(rollbackFor = Exception.class)
    public Alert markHandled(Long id) {
        Alert alert = alertMapper.selectById(id);
        if (alert == null) {
            throw new IllegalArgumentException("预警不存在");
        }
        alert.setHandled(1);
        alertMapper.updateById(alert);
        evictAlertCaches(alert.getEmployeeId());
        return alert;
    }

    public long openCount() {
        return cacheService.getOrLoad("alert:open-count", QUERY_CACHE_TTL,
                () -> alertMapper.selectCount(new LambdaQueryWrapper<Alert>().eq(Alert::getHandled, 0)),
                Long.class);
    }

    private long safePage(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    private long safeSize(Integer size) {
        return size == null || size < 1 ? 10 : Math.min(size, 100);
    }

    private void evictAlertCaches(String employeeId) {
        cacheService.evict("alert:my:" + employeeId, "alert:recent", "alert:open-count");
        cacheService.evictByPrefix("alert:page:");
        cacheService.evictByPrefix("dashboard:");
    }

    private String value(String text) {
        return StringUtils.hasText(text) ? text : "_";
    }
}

package com.bank.hr.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bank.hr.dto.PageQueryDTO;
import com.bank.hr.entity.Alert;
import com.bank.hr.service.AlertService;
import com.bank.hr.service.LivePerformanceProducerService;
import com.bank.hr.util.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin-api/alerts")
public class AdminAlertController {
    private final AlertService alertService;
    private final LivePerformanceProducerService livePerformanceProducerService;

    public AdminAlertController(AlertService alertService,
                                LivePerformanceProducerService livePerformanceProducerService) {
        this.alertService = alertService;
        this.livePerformanceProducerService = livePerformanceProducerService;
    }

    @GetMapping
    public Result<Page<Alert>> page(PageQueryDTO query) {
        return Result.ok(alertService.page(query));
    }

    @PutMapping("/{id}/handled")
    public Result<Alert> handled(@PathVariable Long id) {
        return Result.ok(alertService.markHandled(id));
    }

    @GetMapping("/producer/status")
    public Result<Object> producerStatus() {
        return Result.ok(livePerformanceProducerService.currentStatus());
    }

    @PutMapping("/producer/toggle")
    public Result<Object> toggleProducer(@RequestParam Boolean enabled) {
        return Result.ok(livePerformanceProducerService.updateEnabled(Boolean.TRUE.equals(enabled)));
    }
}

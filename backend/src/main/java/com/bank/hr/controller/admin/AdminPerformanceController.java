package com.bank.hr.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bank.hr.dto.ChartDataVO;
import com.bank.hr.dto.PageQueryDTO;
import com.bank.hr.dto.PerformanceFormDTO;
import com.bank.hr.entity.Performance;
import com.bank.hr.service.PerformanceService;
import com.bank.hr.util.Result;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin-api/performance")
public class AdminPerformanceController {
    private final PerformanceService performanceService;

    public AdminPerformanceController(PerformanceService performanceService) {
        this.performanceService = performanceService;
    }

    @GetMapping("/list")
    public Result<Page<Performance>> page(PageQueryDTO query) {
        return Result.ok(performanceService.page(query));
    }

    @PostMapping
    public Result<Performance> create(@RequestBody PerformanceFormDTO dto) {
        dto.setId(null);
        return Result.ok(performanceService.save(dto));
    }

    @PutMapping("/{id}")
    public Result<Performance> update(@PathVariable Long id, @RequestBody PerformanceFormDTO dto) {
        dto.setId(id);
        return Result.ok(performanceService.save(dto));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        performanceService.delete(id);
        return Result.ok();
    }

    @GetMapping("/trend")
    public Result<List<ChartDataVO>> trend() {
        return Result.ok(performanceService.monthlyAverageTrend());
    }

    @GetMapping("/distribution")
    public Result<List<ChartDataVO>> distribution(@RequestParam(required = false) String month) {
        return Result.ok(performanceService.scoreDistribution(month));
    }
}

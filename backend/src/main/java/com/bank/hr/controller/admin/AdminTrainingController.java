package com.bank.hr.controller.admin;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.bank.hr.dto.ChartDataVO;
import com.bank.hr.dto.PageQueryDTO;
import com.bank.hr.dto.TrainingFormDTO;
import com.bank.hr.entity.Training;
import com.bank.hr.service.TrainingService;
import com.bank.hr.util.Result;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin-api/training")
public class AdminTrainingController {
    private final TrainingService trainingService;

    public AdminTrainingController(TrainingService trainingService) {
        this.trainingService = trainingService;
    }

    @GetMapping("/list")
    public Result<Page<Training>> page(PageQueryDTO query) {
        return Result.ok(trainingService.page(query));
    }

    @PostMapping
    public Result<Training> create(@RequestBody TrainingFormDTO dto) {
        dto.setId(null);
        return Result.ok(trainingService.save(dto));
    }

    @PutMapping("/{id}")
    public Result<Training> update(@PathVariable Long id, @RequestBody TrainingFormDTO dto) {
        dto.setId(id);
        return Result.ok(trainingService.save(dto));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        trainingService.delete(id);
        return Result.ok();
    }

    @GetMapping("/chart")
    public Result<List<ChartDataVO>> chart() {
        return Result.ok(trainingService.typeStats());
    }
}

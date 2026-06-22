package com.bank.hr.controller.admin;

import com.bank.hr.dto.ChartDataVO;
import com.bank.hr.dto.DashboardVO;
import com.bank.hr.dto.LivePerformanceSnapshot;
import com.bank.hr.service.AttendanceService;
import com.bank.hr.service.DashboardService;
import com.bank.hr.service.FlinkAnalysisService;
import com.bank.hr.service.LivePerformanceFlinkService;
import com.bank.hr.service.LivePerformanceStatusService;
import com.bank.hr.service.PerformanceService;
import com.bank.hr.service.TrainingService;
import com.bank.hr.util.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin-api/dashboard")
public class AdminDashboardController {
    private final DashboardService dashboardService;
    private final AttendanceService attendanceService;
    private final PerformanceService performanceService;
    private final TrainingService trainingService;
    private final FlinkAnalysisService flinkAnalysisService;
    private final LivePerformanceFlinkService livePerformanceFlinkService;
    private final LivePerformanceStatusService livePerformanceStatusService;

    public AdminDashboardController(DashboardService dashboardService,
                                    AttendanceService attendanceService,
                                    PerformanceService performanceService,
                                    TrainingService trainingService,
                                    FlinkAnalysisService flinkAnalysisService,
                                    LivePerformanceFlinkService livePerformanceFlinkService,
                                    LivePerformanceStatusService livePerformanceStatusService) {
        this.dashboardService = dashboardService;
        this.attendanceService = attendanceService;
        this.performanceService = performanceService;
        this.trainingService = trainingService;
        this.flinkAnalysisService = flinkAnalysisService;
        this.livePerformanceFlinkService = livePerformanceFlinkService;
        this.livePerformanceStatusService = livePerformanceStatusService;
    }

    @GetMapping("/overview")
    public Result<DashboardVO> overview() {
        return Result.ok(dashboardService.overview());
    }

    @GetMapping("/attendance-chart")
    public Result<List<ChartDataVO>> attendanceChart(@RequestParam(required = false) String month) {
        return Result.ok(attendanceService.statusStats(month));
    }

    @GetMapping("/performance-chart")
    public Result<List<ChartDataVO>> performanceChart() {
        return Result.ok(performanceService.monthlyAverageTrend());
    }

    @GetMapping("/training-chart")
    public Result<List<ChartDataVO>> trainingChart() {
        return Result.ok(trainingService.typeStats());
    }

    @GetMapping("/collaboration-graph")
    public Result<List<Map<String, Object>>> collaborationGraph() {
        return Result.ok(dashboardService.collaborationGraph());
    }

    @GetMapping("/live-performance")
    public Result<LivePerformanceSnapshot> livePerformance() {
        return Result.ok(livePerformanceFlinkService.currentSnapshot());
    }

    @GetMapping("/live-performance/status")
    public Result<Map<String, Object>> livePerformanceStatus() {
        return Result.ok(livePerformanceStatusService.producerStatus());
    }

    @PostMapping("/analysis/run")
    public Result<Map<String, Object>> runAnalysis() {
        return Result.ok(flinkAnalysisService.runOnce());
    }
}

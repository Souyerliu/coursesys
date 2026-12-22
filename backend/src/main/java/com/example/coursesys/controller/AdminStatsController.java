package com.example.coursesys.controller;

import com.example.coursesys.common.api.ApiResponse;
import com.example.coursesys.dto.response.ClassStatsResponse;
import com.example.coursesys.dto.response.RoundStatsResponse;
import com.example.coursesys.dto.response.StatsOverviewResponse;
import com.example.coursesys.service.stats.StatsService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/stats")
public class AdminStatsController {

    private final StatsService statsService;

    public AdminStatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/overview")
    public ApiResponse<StatsOverviewResponse> overview() {
        return ApiResponse.ok(statsService.overview());
    }

    @GetMapping("/rounds")
    public ApiResponse<List<RoundStatsResponse>> rounds() {
        return ApiResponse.ok(statsService.roundStats());
    }

    @GetMapping("/classes")
    public ApiResponse<List<ClassStatsResponse>> classes(
            @RequestParam(defaultValue = "fillRate") String sort,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return ApiResponse.ok(statsService.classStats(sort, limit));
    }
}
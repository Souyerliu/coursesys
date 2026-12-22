package com.example.coursesys.service.stats;

import com.example.coursesys.dto.response.ClassStatsResponse;
import com.example.coursesys.dto.response.RoundStatsResponse;
import com.example.coursesys.dto.response.StatsOverviewResponse;

import java.util.List;

public interface StatsService {

    StatsOverviewResponse overview();

    List<RoundStatsResponse> roundStats();

    List<ClassStatsResponse> classStats(String sort, int limit);
}
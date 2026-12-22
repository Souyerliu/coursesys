package com.example.coursesys.service.stats;

import com.example.coursesys.dto.response.ClassStatsResponse;
import com.example.coursesys.dto.response.RoundStatsResponse;
import com.example.coursesys.dto.response.StatsOverviewResponse;
import com.example.coursesys.mapper.StatsMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StatsServiceImpl implements StatsService {

    private final StatsMapper statsMapper;

    public StatsServiceImpl(StatsMapper statsMapper) {
        this.statsMapper = statsMapper;
    }

    @Override
    public StatsOverviewResponse overview() {
        return statsMapper.selectOverview();
    }

    @Override
    public List<RoundStatsResponse> roundStats() {
        return statsMapper.selectRoundStats();
    }

    @Override
    public List<ClassStatsResponse> classStats(String sort, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 100));
        String safeSort = "bidCount".equals(sort) ? "bidCount" : "fillRate";
        return statsMapper.selectClassStats(safeLimit, safeSort);
    }
}
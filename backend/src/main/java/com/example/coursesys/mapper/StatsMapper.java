package com.example.coursesys.mapper;

import com.example.coursesys.dto.response.ClassStatsResponse;
import com.example.coursesys.dto.response.RoundStatsResponse;
import com.example.coursesys.dto.response.StatsOverviewResponse;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface StatsMapper {

    StatsOverviewResponse selectOverview();

    List<RoundStatsResponse> selectRoundStats();

    List<ClassStatsResponse> selectClassStats(@Param("limit") int limit, @Param("sort") String sort);
}
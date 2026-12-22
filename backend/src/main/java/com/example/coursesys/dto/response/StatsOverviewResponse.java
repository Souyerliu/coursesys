package com.example.coursesys.dto.response;

import lombok.Data;

@Data
public class StatsOverviewResponse {
    private Long studentCount;
    private Long courseCount;
    private Long classCount;
    private Long totalCapacity;
    private Long enrolledCount;
    private Long pendingReleaseCount;
    private Double fillRate;
}
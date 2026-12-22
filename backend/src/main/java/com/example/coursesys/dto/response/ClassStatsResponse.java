package com.example.coursesys.dto.response;

import lombok.Data;

@Data
public class ClassStatsResponse {
    private Long classId;
    private String jxbmc;
    private String courseName;
    private Integer capacity;
    private Integer enrolledCount;
    private Integer pendingReleaseCount;
    private Integer availableCount;
    private Double fillRate;
    private Long bidCount;
}
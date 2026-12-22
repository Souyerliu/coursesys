package com.example.coursesys.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 教学班列表项响应（对应设计文档 8.3 节 GET /api/student/classes 与 8.4 节 GET /api/admin/classes）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeachingClassSummaryResponse {
    private Long id;
    private String jxbmc;
    private String courseCode;
    private String courseName;
    private String teacher;
    private String teachingTeam;
    private String college;
    private BigDecimal credits;
    private String courseType;
    private Integer capacity;
    private Integer enrolledCount;
    private Integer pendingReleaseCount;
    private Integer availableCount;
    private String scheduleText;
    private String locationText;
    private String restrictionText;
    private String gradeText;
}

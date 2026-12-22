package com.example.coursesys.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 教学班详情响应（对应设计文档 8.3 节 GET /api/student/classes/{classId}）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeachingClassDetailResponse {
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
    private String restrictionText;
    private String gradeText;
    private List<MeetingInfo> meetings;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MeetingInfo {
        private Integer seq;
        private Integer weekday;
        private String weekdayText;
        private Long weekMask;
        private Long periodMask;
        private String weekText;
        private String periodText;
        private String timeText;
        private String location;
    }
}

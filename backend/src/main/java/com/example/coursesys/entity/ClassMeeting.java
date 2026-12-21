package com.example.coursesys.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ClassMeeting {
    private Long id;
    private Long classId;
    private Integer seq;
    private Integer weekday;
    private Long weekMask;
    private Long periodMask;
    private String weekText;
    private String periodText;
    private String timeText;
    private String location;
    private String sourceRowId;
    private String rawJson;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

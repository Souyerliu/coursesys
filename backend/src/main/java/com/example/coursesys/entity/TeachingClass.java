package com.example.coursesys.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class TeachingClass {
    private Long id;
    private String jxbmc;
    private String kch;
    private String zjs;
    private String jszc;
    private String jsxx;
    private String campusCode;
    private String scheduleText;
    private String locationText;
    private String nj;
    private String jxbzc;
    private String xkbz;
    private String kcxzmc;
    private String kzmc;
    private Integer capacity;
    private Integer enrolledCount;
    private Integer pendingReleaseCount;
    private Integer availableCount;
    private String sourceRowId;
    private String rawJson;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

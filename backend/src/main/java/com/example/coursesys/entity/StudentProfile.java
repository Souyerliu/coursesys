package com.example.coursesys.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class StudentProfile {
    private Long id;
    private Long userId;
    private String studentNo;
    private String name;
    private Integer gradeYear;
    private String college;
    private String major;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

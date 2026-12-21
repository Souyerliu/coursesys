package com.example.coursesys.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AdminActionLog {
    private Long id;
    private Long actorId;
    private String action;
    private String targetType;
    private String targetId;
    private String detailJson;
    private LocalDateTime createdAt;
}

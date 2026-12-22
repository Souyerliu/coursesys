package com.example.coursesys.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 教务审计日志响应项（对应设计文档 8.4 节 GET /api/admin/logs）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminLogResponse {
    private Long id;
    private String actorName;
    private String action;
    private String targetType;
    private String targetId;
    private Object detail;
    private LocalDateTime createdAt;
}

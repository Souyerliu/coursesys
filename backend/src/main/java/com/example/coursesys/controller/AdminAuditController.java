package com.example.coursesys.controller;

import com.example.coursesys.common.api.ApiResponse;
import com.example.coursesys.common.api.PageResult;
import com.example.coursesys.dto.response.AdminLogResponse;
import com.example.coursesys.service.audit.AdminAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 教务端操作审计日志查询接口。
 */
@RestController
@RequestMapping("/api/admin/logs")
@RequiredArgsConstructor
public class AdminAuditController {

    private final AdminAuditService adminAuditService;

    @GetMapping
    public ApiResponse<PageResult<AdminLogResponse>> listLogs(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size) {

        return ApiResponse.ok(adminAuditService.queryLogs(page, size));
    }
}

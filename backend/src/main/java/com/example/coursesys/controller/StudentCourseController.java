package com.example.coursesys.controller;

import com.example.coursesys.common.api.ApiResponse;
import com.example.coursesys.common.api.PageResult;
import com.example.coursesys.dto.response.TeachingClassDetailResponse;
import com.example.coursesys.dto.response.TeachingClassSummaryResponse;
import com.example.coursesys.service.catalog.CourseQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 学生端课程与教学班查询接口（独立于 StudentSelectionController，避免与选课/志愿模块冲突）。
 */
@RestController
@RequestMapping("/api/student/classes")
@RequiredArgsConstructor
public class StudentCourseController {

    private final CourseQueryService courseQueryService;

    @GetMapping
    public ApiResponse<PageResult<TeachingClassSummaryResponse>> listClasses(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String college,
            @RequestParam(required = false) String courseType,
            @RequestParam(required = false) Boolean hasSeat,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size) {

        return ApiResponse.ok(courseQueryService.queryClasses(
                keyword, college, courseType, hasSeat, null, page, size));
    }

    @GetMapping("/{classId}")
    public ApiResponse<TeachingClassDetailResponse> getClassDetail(@PathVariable Long classId) {
        return ApiResponse.ok(courseQueryService.getClassDetail(classId));
    }
}

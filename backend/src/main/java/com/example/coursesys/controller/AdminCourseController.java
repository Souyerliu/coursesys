package com.example.coursesys.controller;

import com.example.coursesys.common.api.ApiResponse;
import com.example.coursesys.common.api.ErrorCode;
import com.example.coursesys.common.api.PageResult;
import com.example.coursesys.common.exception.BusinessException;
import com.example.coursesys.dto.response.CourseImportResponse;
import com.example.coursesys.dto.response.TeachingClassSummaryResponse;
import com.example.coursesys.security.LoginUser;
import com.example.coursesys.service.catalog.CourseQueryService;
import com.example.coursesys.service.importdata.CourseImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

/**
 * 教务端课程查询与导入接口。
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminCourseController {

    private final CourseQueryService courseQueryService;
    private final CourseImportService courseImportService;

    @GetMapping("/classes")
    public ApiResponse<PageResult<TeachingClassSummaryResponse>> listClasses(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String college,
            @RequestParam(required = false) String courseType,
            @RequestParam(required = false) Boolean hasSeat,
            @RequestParam(required = false) Boolean isFull,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size) {

        return ApiResponse.ok(courseQueryService.queryClasses(
                keyword, college, courseType, hasSeat, isFull, page, size));
    }

    @PostMapping("/import/courses")
    public ApiResponse<CourseImportResponse> importCourses(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal LoginUser loginUser) {

        if (loginUser == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.IMPORT_FORMAT_ERROR, "上传的课程 JSON 文件不能为空");
        }
        try (InputStream is = file.getInputStream()) {
            return ApiResponse.ok(courseImportService.importCourses(is, loginUser.getUserId()));
        } catch (IOException ex) {
            throw new BusinessException(ErrorCode.IMPORT_FORMAT_ERROR, "读取上传文件失败：" + ex.getMessage());
        }
    }
}

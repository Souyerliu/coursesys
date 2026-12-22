package com.example.coursesys.api;

import com.example.coursesys.common.api.ErrorCode;
import com.example.coursesys.common.api.PageResult;
import com.example.coursesys.common.exception.BusinessException;
import com.example.coursesys.common.exception.GlobalExceptionHandler;
import com.example.coursesys.common.util.TraceIdFilter;
import com.example.coursesys.controller.AdminAuditController;
import com.example.coursesys.controller.AdminCourseController;
import com.example.coursesys.controller.AuthController;
import com.example.coursesys.controller.StudentCourseController;
import com.example.coursesys.dto.response.AdminLogResponse;
import com.example.coursesys.dto.response.CourseImportResponse;
import com.example.coursesys.dto.response.LoginResponse;
import com.example.coursesys.dto.response.TeachingClassSummaryResponse;
import com.example.coursesys.security.JwtAuthenticationFilter;
import com.example.coursesys.security.JwtTokenProvider;
import com.example.coursesys.security.SecurityConfig;
import com.example.coursesys.service.audit.AdminAuditService;
import com.example.coursesys.service.auth.AuthService;
import com.example.coursesys.service.catalog.CourseQueryService;
import com.example.coursesys.service.importdata.CourseImportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        AuthController.class,
        AdminCourseController.class,
        StudentCourseController.class,
        AdminAuditController.class
})
@Import({
        SecurityConfig.class,
        JwtTokenProvider.class,
        JwtAuthenticationFilter.class,
        GlobalExceptionHandler.class,
        TraceIdFilter.class
})
class WebSecurityAndApiMockMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private CourseQueryService courseQueryService;

    @MockitoBean
    private CourseImportService courseImportService;

    @MockitoBean
    private AdminAuditService adminAuditService;

    @Test
    void unauthenticatedRequestShouldReturn401WithTraceId() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists("X-Trace-Id"))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }

    @Test
    void loginWithBlankFieldsShouldReturn400ValidationError() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void loginSuccessShouldReturnOkEnvelope() throws Exception {
        LoginResponse mockResp = LoginResponse.builder()
                .token("dummy-token")
                .tokenType("Bearer")
                .expiresAt(OffsetDateTime.now().plusHours(4))
                .user(LoginResponse.UserSummary.builder()
                        .id(1L)
                        .username("20260001")
                        .role("STUDENT")
                        .displayName("学生20260001")
                        .build())
                .build();
        when(authService.login(any())).thenReturn(mockResp);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"20260001\",\"password\":\"Student@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.user.role").value("STUDENT"));
    }

    @Test
    void studentAccessingAdminEndpointShouldReturn403Forbidden() throws Exception {
        String studentToken = jwtTokenProvider.generateToken(10L, "20260001", "STUDENT", "测试学生").token();

        mockMvc.perform(get("/api/admin/logs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void adminAccessingStudentEndpointShouldReturn403Forbidden() throws Exception {
        String adminToken = jwtTokenProvider.generateToken(1L, "admin", "ADMIN", "教务管理员").token();

        mockMvc.perform(get("/api/student/classes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void studentCanQueryClassesAndMissingClassReturns404() throws Exception {
        String studentToken = jwtTokenProvider.generateToken(10L, "20260001", "STUDENT", "测试学生").token();

        TeachingClassSummaryResponse item = TeachingClassSummaryResponse.builder()
                .id(1L)
                .jxbmc("(2026-2027-2)-COMM0707.01")
                .courseCode("COMM0707")
                .courseName("设计的秘密")
                .capacity(40)
                .availableCount(40)
                .build();
        when(courseQueryService.queryClasses(eq("COMM0707"), eq(null), eq(null), eq(true), eq(null), eq(1), eq(20)))
                .thenReturn(PageResult.of(List.of(item), 1, 1, 20));
        when(courseQueryService.getClassDetail(99999L))
                .thenThrow(new BusinessException(ErrorCode.NOT_FOUND, "教学班不存在：99999"));

        mockMvc.perform(get("/api/student/classes")
                        .param("keyword", "COMM0707")
                        .param("hasSeat", "true")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].courseCode").value("COMM0707"));

        mockMvc.perform(get("/api/student/classes/99999")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + studentToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void adminCanImportCoursesAndQueryAuditLogs() throws Exception {
        String adminToken = jwtTokenProvider.generateToken(1L, "admin", "ADMIN", "教务管理员").token();

        CourseImportResponse importResp = CourseImportResponse.builder()
                .rawRecords(4079)
                .coursesUpserted(1885)
                .classesUpserted(3142)
                .meetingsUpserted(3983)
                .duplicateRowsSkipped(96)
                .noTimeClasses(381)
                .durationMs(800)
                .build();
        when(courseImportService.importCourses(any(), eq(1L))).thenReturn(importResp);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "courses.json",
                MediaType.APPLICATION_JSON_VALUE,
                "[{}]".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/admin/import/courses")
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.coursesUpserted").value(1885))
                .andExpect(jsonPath("$.data.classesUpserted").value(3142));

        AdminLogResponse logItem = AdminLogResponse.builder()
                .id(1L)
                .actorName("教务管理员")
                .action("IMPORT_COURSES")
                .targetType("CAMPAIGN")
                .targetId("1")
                .detail(Map.of("rawRecords", 4079))
                .createdAt(LocalDateTime.of(2026, 12, 22, 18, 30, 0))
                .build();
        when(adminAuditService.queryLogs(1, 20)).thenReturn(PageResult.of(List.of(logItem), 1, 1, 20));

        mockMvc.perform(get("/api/admin/logs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.records[0].action").value("IMPORT_COURSES"))
                .andExpect(jsonPath("$.data.records[0].detail.rawRecords").value(4079));
    }

    @Test
    void adminImportInNonDraftStateShouldReturn409Conflict() throws Exception {
        String adminToken = jwtTokenProvider.generateToken(1L, "admin", "ADMIN", "教务管理员").token();
        when(courseImportService.importCourses(any(), eq(1L)))
                .thenThrow(new BusinessException(ErrorCode.ROUND_STATE_CONFLICT, "仅 DRAFT 状态允许导入"));

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "courses.json",
                MediaType.APPLICATION_JSON_VALUE,
                "[{}]".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/admin/import/courses")
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ROUND_STATE_CONFLICT"));
    }
}

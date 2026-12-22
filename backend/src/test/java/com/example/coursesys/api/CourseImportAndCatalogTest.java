package com.example.coursesys.api;

import com.example.coursesys.common.api.ErrorCode;
import com.example.coursesys.common.api.PageResult;
import com.example.coursesys.common.exception.BusinessException;
import com.example.coursesys.dto.response.AdminLogResponse;
import com.example.coursesys.dto.response.TeachingClassDetailResponse;
import com.example.coursesys.dto.response.TeachingClassSummaryResponse;
import com.example.coursesys.entity.ClassMeeting;
import com.example.coursesys.entity.SelectionCampaign;
import com.example.coursesys.enums.CampaignState;
import com.example.coursesys.mapper.AdminActionLogMapper;
import com.example.coursesys.mapper.ClassMeetingMapper;
import com.example.coursesys.mapper.CourseMapper;
import com.example.coursesys.mapper.SelectionCampaignMapper;
import com.example.coursesys.mapper.TeachingClassMapper;
import com.example.coursesys.service.audit.AdminAuditService;
import com.example.coursesys.service.catalog.CourseQueryService;
import com.example.coursesys.service.importdata.CourseImportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourseImportAndCatalogTest {

    @Mock
    private SelectionCampaignMapper selectionCampaignMapper;
    @Mock
    private CourseMapper courseMapper;
    @Mock
    private TeachingClassMapper teachingClassMapper;
    @Mock
    private ClassMeetingMapper classMeetingMapper;
    @Mock
    private AdminActionLogMapper adminActionLogMapper;
    @Mock
    private TransactionTemplate transactionTemplate;

    private AdminAuditService adminAuditService;
    private CourseImportService courseImportService;
    private CourseQueryService courseQueryService;

    @BeforeEach
    void setUp() {
        adminAuditService = new AdminAuditService(adminActionLogMapper);
        courseImportService = new CourseImportService(
                selectionCampaignMapper,
                courseMapper,
                teachingClassMapper,
                classMeetingMapper,
                adminAuditService,
                transactionTemplate
        );
        courseQueryService = new CourseQueryService(teachingClassMapper, classMeetingMapper);
    }

    @Test
    void parseFullRealCourseDatasetShouldMatchDesignDocMetrics() throws Exception {
        Path datasetPath = Path.of("..", "data", "Parsed_2026-2027_Spring_under.json").normalize();
        assertThat(Files.exists(datasetPath))
                .as("全量课程数据文件应存在：%s", datasetPath.toAbsolutePath())
                .isTrue();

        try (InputStream is = Files.newInputStream(datasetPath)) {
            CourseImportService.ParsedImportData parsed = courseImportService.parseAndValidate(is);

            assertThat(parsed.rawRecords()).isEqualTo(4079);
            assertThat(parsed.courses()).hasSize(1885);
            assertThat(parsed.classes()).hasSize(3142);
            assertThat(parsed.meetings()).hasSize(3983);
            assertThat(parsed.duplicateRowsSkipped()).isEqualTo(96);
            assertThat(parsed.noTimeClasses()).isEqualTo(381);
        }
    }

    @Test
    void importCoursesShouldRejectWhenCampaignIsNotDraft() {
        SelectionCampaign runningCampaign = new SelectionCampaign();
        runningCampaign.setId(1L);
        runningCampaign.setState(CampaignState.RUNNING.name());
        when(selectionCampaignMapper.selectCurrent()).thenReturn(runningCampaign);

        InputStream dummy = new ByteArrayInputStream("[]".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> courseImportService.importCourses(dummy, 1L))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.ROUND_STATE_CONFLICT.getCode());

        verify(courseMapper, never()).upsertBatch(any());
    }

    @Test
    void parseInvalidJsonShouldThrowImportFormatErrorWithDetails() {
        String badJson = "[{\"kch\":\"\",\"kcmc\":\"测试\",\"kkxy\":\"学院\",\"xf\":2,\"xn\":\"2026-2027\",\"jxbmc\":\"J1\",\"limit\":0}]";
        InputStream is = new ByteArrayInputStream(badJson.getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> courseImportService.parseAndValidate(is))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException be = (BusinessException) ex;
                    assertThat(be.getCode()).isEqualTo(ErrorCode.IMPORT_FORMAT_ERROR.getCode());
                    assertThat(be.getData()).isInstanceOf(List.class);
                    @SuppressWarnings("unchecked")
                    List<String> errors = (List<String>) be.getData();
                    assertThat(errors).hasSizeGreaterThanOrEqualTo(2);
                });
    }

    @Test
    void getClassDetailShouldMapMeetingsAndWeekdayText() {
        TeachingClassSummaryResponse summary = TeachingClassSummaryResponse.builder()
                .id(123L)
                .jxbmc("(2026-2027-2)-COMM0707.01")
                .courseCode("COMM0707")
                .courseName("设计的秘密")
                .capacity(40)
                .enrolledCount(10)
                .pendingReleaseCount(0)
                .availableCount(30)
                .build();

        ClassMeeting m1 = new ClassMeeting();
        m1.setSeq(1);
        m1.setWeekday(3);
        m1.setWeekMask(4095L);
        m1.setPeriodMask(7168L);
        m1.setWeekText("1-12周");
        m1.setPeriodText("11-13节");
        m1.setTimeText("星期三第11-13节{1-12周}");
        m1.setLocation("闵行校区 闵二教110");

        ClassMeeting m2 = new ClassMeeting();
        m2.setSeq(2);
        m2.setWeekday(0);
        m2.setWeekMask(0L);
        m2.setPeriodMask(0L);

        when(teachingClassMapper.selectClassSummaryById(123L)).thenReturn(summary);
        when(classMeetingMapper.selectByClassId(123L)).thenReturn(List.of(m1, m2));

        TeachingClassDetailResponse detail = courseQueryService.getClassDetail(123L);
        assertThat(detail.getCourseCode()).isEqualTo("COMM0707");
        assertThat(detail.getMeetings()).hasSize(2);
        assertThat(detail.getMeetings().get(0).getWeekdayText()).isEqualTo("周三");
        assertThat(detail.getMeetings().get(1).getWeekdayText()).isEqualTo("时间待定");
    }

    @Test
    void getClassDetailShouldThrowNotFoundWhenMissing() {
        when(teachingClassMapper.selectClassSummaryById(99999L)).thenReturn(null);

        assertThatThrownBy(() -> courseQueryService.getClassDetail(99999L))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.NOT_FOUND.getCode());
    }

    @Test
    void queryAuditLogsShouldParseDetailJsonIntoObject() {
        AdminActionLogMapper.AdminLogWithActor row = new AdminActionLogMapper.AdminLogWithActor();
        row.setId(1L);
        row.setActorId(1L);
        row.setActorName("教务管理员");
        row.setAction("IMPORT_COURSES");
        row.setTargetType("CAMPAIGN");
        row.setTargetId("1");
        row.setDetailJson("{\"rawRecords\":4079,\"coursesUpserted\":1885}");
        row.setCreatedAt(LocalDateTime.of(2026, 12, 22, 18, 0, 0));

        when(adminActionLogMapper.countAll()).thenReturn(1L);
        when(adminActionLogMapper.selectPageWithActor(0, 20)).thenReturn(List.of(row));

        PageResult<AdminLogResponse> page = adminAuditService.queryLogs(1, 20);
        assertThat(page.getTotal()).isEqualTo(1L);
        assertThat(page.getRecords()).hasSize(1);
        AdminLogResponse item = page.getRecords().get(0);
        assertThat(item.getActorName()).isEqualTo("教务管理员");
        assertThat(item.getDetail()).isInstanceOf(Map.class);
        @SuppressWarnings("unchecked")
        Map<String, Object> detailMap = (Map<String, Object>) item.getDetail();
        assertThat(detailMap.get("rawRecords")).isEqualTo(4079);
    }
}

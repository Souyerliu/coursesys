package com.example.coursesys.service.importdata;

import com.example.coursesys.common.api.ErrorCode;
import com.example.coursesys.common.exception.BusinessException;
import com.example.coursesys.dto.response.CourseImportResponse;
import com.example.coursesys.entity.ClassMeeting;
import com.example.coursesys.entity.Course;
import com.example.coursesys.entity.SelectionCampaign;
import com.example.coursesys.entity.TeachingClass;
import com.example.coursesys.enums.CampaignState;
import com.example.coursesys.mapper.ClassMeetingMapper;
import com.example.coursesys.mapper.CourseMapper;
import com.example.coursesys.mapper.SelectionCampaignMapper;
import com.example.coursesys.mapper.TeachingClassMapper;
import com.example.coursesys.service.audit.AdminAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 全量课程 JSON 导入服务（幂等 upsert，仅允许活动 DRAFT 状态执行）。
 */
@Service
@RequiredArgsConstructor
public class CourseImportService {

    private static final int BATCH_SIZE = 500;
    private static final int MAX_ERRORS = 50;
    private static final ObjectMapper JSON = JsonMapper.builder().build();

    private final SelectionCampaignMapper selectionCampaignMapper;
    private final CourseMapper courseMapper;
    private final TeachingClassMapper teachingClassMapper;
    private final ClassMeetingMapper classMeetingMapper;
    private final AdminAuditService adminAuditService;
    private final TransactionTemplate transactionTemplate;

    public CourseImportResponse importCourses(InputStream inputStream, Long actorId) {
        long startNs = System.nanoTime();

        SelectionCampaign campaign = selectionCampaignMapper.selectCurrent();
        if (campaign == null) {
            throw new BusinessException(ErrorCode.ROUND_STATE_CONFLICT, "未找到已初始化的选课活动，请先执行初始化 SQL");
        }
        if (!CampaignState.DRAFT.name().equals(campaign.getState())) {
            throw new BusinessException(ErrorCode.ROUND_STATE_CONFLICT,
                    "仅在选课活动处于 DRAFT 状态时允许导入课程数据，当前状态：" + campaign.getState());
        }

        ParsedImportData parsed = parseAndValidate(inputStream);

        transactionTemplate.executeWithoutResult(status -> {
            batchExecute(parsed.courses(), courseMapper::upsertBatch);
            batchExecute(parsed.classes(), teachingClassMapper::upsertBatch);

            List<TeachingClass> savedClasses = teachingClassMapper.selectAllIdAndJxbmc();
            Map<String, Long> jxbmcToId = new HashMap<>(savedClasses.size() * 2);
            for (TeachingClass tc : savedClasses) {
                jxbmcToId.put(tc.getJxbmc(), tc.getId());
            }

            List<ClassMeeting> meetingsToSave = new ArrayList<>(parsed.meetings().size());
            for (MeetingDraft draft : parsed.meetings()) {
                Long classId = jxbmcToId.get(draft.jxbmc());
                if (classId == null) {
                    throw new BusinessException(ErrorCode.INTERNAL_ERROR, "未能解析教学班 ID：" + draft.jxbmc());
                }
                ClassMeeting meeting = draft.meeting();
                meeting.setClassId(classId);
                meetingsToSave.add(meeting);
            }
            batchExecute(meetingsToSave, classMeetingMapper::upsertBatch);

            long durationMs = (System.nanoTime() - startNs) / 1_000_000L;
            CourseImportResponse summary = CourseImportResponse.builder()
                    .rawRecords(parsed.rawRecords())
                    .coursesUpserted(parsed.courses().size())
                    .classesUpserted(parsed.classes().size())
                    .meetingsUpserted(meetingsToSave.size())
                    .duplicateRowsSkipped(parsed.duplicateRowsSkipped())
                    .noTimeClasses(parsed.noTimeClasses())
                    .durationMs(durationMs)
                    .build();

            adminAuditService.record(
                    actorId,
                    "IMPORT_COURSES",
                    "CAMPAIGN",
                    String.valueOf(campaign.getId()),
                    toJsonQuietly(summary)
            );
        });

        long durationMs = (System.nanoTime() - startNs) / 1_000_000L;
        return CourseImportResponse.builder()
                .rawRecords(parsed.rawRecords())
                .coursesUpserted(parsed.courses().size())
                .classesUpserted(parsed.classes().size())
                .meetingsUpserted(parsed.meetings().size())
                .duplicateRowsSkipped(parsed.duplicateRowsSkipped())
                .noTimeClasses(parsed.noTimeClasses())
                .durationMs(durationMs)
                .build();
    }

    /**
     * 解析并校验课程 JSON，不访问数据库（可供单元测试直接校验解析与去重指标）。
     */
    public ParsedImportData parseAndValidate(InputStream inputStream) {
        JsonNode root;
        try {
            root = JSON.readTree(inputStream);
        } catch (JacksonException ex) {
            throw new BusinessException(ErrorCode.IMPORT_FORMAT_ERROR, "无法解析 JSON 文件：" + ex.getMessage(),
                    List.of(ex.getMessage()));
        }

        if (root == null || !root.isArray() || root.isEmpty()) {
            throw new BusinessException(ErrorCode.IMPORT_FORMAT_ERROR, "课程 JSON 必须为非空数组",
                    List.of("根节点必须为非空 JSON 数组"));
        }

        List<String> errors = new ArrayList<>();
        Map<String, Course> courseMap = new LinkedHashMap<>();
        Map<String, TeachingClass> classMap = new LinkedHashMap<>();
        Map<String, Integer> classSeqCounter = new HashMap<>();
        Set<MeetingSignature> meetingSignatures = new HashSet<>();
        Set<String> noTimeClassSet = new HashSet<>();
        List<MeetingDraft> meetingDrafts = new ArrayList<>();
        int duplicateRowsSkipped = 0;

        int rawRecords = root.size();
        for (int i = 0; i < rawRecords; i++) {
            JsonNode row = root.get(i);
            int lineNo = i + 1;
            if (row == null || !row.isObject()) {
                addError(errors, "第 " + lineNo + " 条记录不是 JSON 对象");
                continue;
            }

            String kch = readText(row, "kch");
            String kcmc = readText(row, "kcmc");
            String kkxy = readText(row, "kkxy");
            BigDecimal xf = readDecimal(row, "xf");
            Integer rwzxs = readInt(row, "rwzxs", 0);
            String xn = readText(row, "xn");
            String kcxzmc = readText(row, "kcxzmc");
            String kzmc = readText(row, "kzmc");

            String jxbmc = readText(row, "jxbmc");
            Integer capacity = readInt(row, "limit", null);
            Integer weekday = readInt(row, "xqj", 0);
            Long weekMask = readLong(row, "zcd", 0L);
            Long periodMask = readLong(row, "cdjc", 0L);

            if (isBlank(kch)) {
                addError(errors, "第 " + lineNo + " 条缺少必填字段 kch");
            }
            if (isBlank(kcmc)) {
                addError(errors, "第 " + lineNo + " 条缺少必填字段 kcmc");
            }
            if (isBlank(kkxy)) {
                addError(errors, "第 " + lineNo + " 条缺少必填字段 kkxy");
            }
            if (xf == null) {
                addError(errors, "第 " + lineNo + " 条缺少或非法的学分字段 xf");
            }
            if (isBlank(xn)) {
                addError(errors, "第 " + lineNo + " 条缺少必填字段 xn");
            }
            if (isBlank(jxbmc)) {
                addError(errors, "第 " + lineNo + " 条缺少必填字段 jxbmc");
            }
            if (capacity == null || capacity <= 0) {
                addError(errors, "第 " + lineNo + " 条容量字段 limit 必须为正整数");
            }
            if (weekday == null || weekday < 0 || weekday > 7) {
                addError(errors, "第 " + lineNo + " 条星期字段 xqj 必须在 0-7 之间");
            }
            if (weekMask == null || weekMask < 0 || periodMask == null || periodMask < 0) {
                addError(errors, "第 " + lineNo + " 条时间位图字段 zcd/cdjc 不能为负数");
            }

            if (!errors.isEmpty()) {
                if (errors.size() >= MAX_ERRORS) {
                    break;
                }
                continue;
            }

            String rawJson = toJsonQuietly(row);
            String sourceRowId = readText(row, "row_id");

            courseMap.computeIfAbsent(kch, key -> {
                Course c = new Course();
                c.setKch(kch);
                c.setKcmc(kcmc);
                c.setKkxy(kkxy);
                c.setXf(xf);
                c.setRwzxs(rwzxs != null ? rwzxs : 0);
                c.setXn(xn);
                c.setKcxzmc(kcxzmc);
                c.setKzmc(kzmc);
                return c;
            });

            TeachingClass existingClass = classMap.get(jxbmc);
            if (existingClass == null) {
                TeachingClass tc = new TeachingClass();
                tc.setJxbmc(jxbmc);
                tc.setKch(kch);
                tc.setZjs(readText(row, "zjs"));
                tc.setJszc(readText(row, "jszc"));
                tc.setJsxx(readText(row, "jsxx"));
                tc.setCampusCode(readText(row, "xq"));
                tc.setScheduleText(readText(row, "sksj"));
                tc.setLocationText(readText(row, "jxdd"));
                tc.setNj(readText(row, "nj"));
                tc.setJxbzc(readText(row, "jxbzc"));
                tc.setXkbz(readText(row, "xkbz"));
                tc.setKcxzmc(kcxzmc);
                tc.setKzmc(kzmc);
                tc.setCapacity(capacity);
                tc.setSourceRowId(sourceRowId);
                tc.setRawJson(rawJson);
                classMap.put(jxbmc, tc);
            } else if (!existingClass.getKch().equals(kch) || !existingClass.getCapacity().equals(capacity)) {
                addError(errors, "第 " + lineNo + " 条教学班 " + jxbmc + " 的 kch/limit 与前文不一致");
                continue;
            }

            if (weekday == 0) {
                noTimeClassSet.add(jxbmc);
            }

            MeetingSignature sig = new MeetingSignature(jxbmc, weekday, weekMask, periodMask);
            if (!meetingSignatures.add(sig)) {
                duplicateRowsSkipped++;
                continue;
            }

            int seq = classSeqCounter.merge(jxbmc, 1, Integer::sum);
            ClassMeeting meeting = new ClassMeeting();
            meeting.setSeq(seq);
            meeting.setWeekday(weekday);
            meeting.setWeekMask(weekMask);
            meeting.setPeriodMask(periodMask);
            meeting.setWeekText(readText(row, "qsjsz"));
            meeting.setPeriodText(readText(row, "skjc"));
            meeting.setTimeText(readText(row, "sksj"));
            meeting.setLocation(readText(row, "jxdd"));
            meeting.setSourceRowId(sourceRowId);
            meeting.setRawJson(rawJson);
            meetingDrafts.add(new MeetingDraft(jxbmc, meeting));
        }

        if (!errors.isEmpty()) {
            throw new BusinessException(ErrorCode.IMPORT_FORMAT_ERROR,
                    "课程数据校验失败，共 " + errors.size() + " 处错误", errors);
        }

        return new ParsedImportData(
                rawRecords,
                new ArrayList<>(courseMap.values()),
                new ArrayList<>(classMap.values()),
                meetingDrafts,
                duplicateRowsSkipped,
                noTimeClassSet.size()
        );
    }

    private static <T> void batchExecute(List<T> items, java.util.function.Consumer<List<T>> consumer) {
        for (int start = 0; start < items.size(); start += BATCH_SIZE) {
            int end = Math.min(start + BATCH_SIZE, items.size());
            consumer.accept(items.subList(start, end));
        }
    }

    private static void addError(List<String> errors, String msg) {
        if (errors.size() < MAX_ERRORS) {
            errors.add(msg);
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static String readText(JsonNode row, String field) {
        JsonNode node = row.get(field);
        if (node == null || node.isNull()) {
            return null;
        }
        String text = node.asString();
        return text == null ? null : text.trim();
    }

    private static Integer readInt(JsonNode row, String field, Integer defaultValue) {
        JsonNode node = row.get(field);
        if (node == null || node.isNull()) {
            return defaultValue;
        }
        if (node.isIntegralNumber()) {
            return node.intValue();
        }
        String text = node.asString();
        if (text == null || text.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Long readLong(JsonNode row, String field, Long defaultValue) {
        JsonNode node = row.get(field);
        if (node == null || node.isNull()) {
            return defaultValue;
        }
        if (node.isIntegralNumber()) {
            return node.longValue();
        }
        String text = node.asString();
        if (text == null || text.isBlank()) {
            return defaultValue;
        }
        try {
            return Long.parseLong(text.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static BigDecimal readDecimal(JsonNode row, String field) {
        JsonNode node = row.get(field);
        if (node == null || node.isNull()) {
            return null;
        }
        if (node.isNumber()) {
            return node.decimalValue();
        }
        String text = node.asString();
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(text.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String toJsonQuietly(Object obj) {
        try {
            return JSON.writeValueAsString(obj);
        } catch (JacksonException ex) {
            return "{}";
        }
    }

    private record MeetingSignature(String jxbmc, int weekday, long weekMask, long periodMask) {
    }

    public record MeetingDraft(String jxbmc, ClassMeeting meeting) {
    }

    public record ParsedImportData(
            int rawRecords,
            List<Course> courses,
            List<TeachingClass> classes,
            List<MeetingDraft> meetings,
            int duplicateRowsSkipped,
            int noTimeClasses
    ) {
    }
}

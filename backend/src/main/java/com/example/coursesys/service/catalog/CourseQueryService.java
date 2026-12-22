package com.example.coursesys.service.catalog;

import com.example.coursesys.common.api.ErrorCode;
import com.example.coursesys.common.api.PageResult;
import com.example.coursesys.common.exception.BusinessException;
import com.example.coursesys.dto.response.TeachingClassDetailResponse;
import com.example.coursesys.dto.response.TeachingClassSummaryResponse;
import com.example.coursesys.entity.ClassMeeting;
import com.example.coursesys.mapper.ClassMeetingMapper;
import com.example.coursesys.mapper.TeachingClassMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * 课程与教学班查询服务（供学生端与教务端复用）。
 */
@Service
@RequiredArgsConstructor
public class CourseQueryService {

    private static final int DEFAULT_PAGE = 1;
    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;

    private final TeachingClassMapper teachingClassMapper;
    private final ClassMeetingMapper classMeetingMapper;

    public PageResult<TeachingClassSummaryResponse> queryClasses(
            String keyword,
            String college,
            String courseType,
            Boolean hasSeat,
            Boolean isFull,
            Integer page,
            Integer size) {

        int safePage = (page == null || page < 1) ? DEFAULT_PAGE : page;
        int safeSize = (size == null || size < 1) ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
        int offset = (safePage - 1) * safeSize;

        String trimmedKeyword = trimToNull(keyword);
        String trimmedCollege = trimToNull(college);
        String trimmedCourseType = trimToNull(courseType);

        long total = teachingClassMapper.countClasses(
                trimmedKeyword, trimmedCollege, trimmedCourseType, hasSeat, isFull);
        if (total == 0) {
            return PageResult.of(Collections.emptyList(), 0, safePage, safeSize);
        }

        List<TeachingClassSummaryResponse> records = teachingClassMapper.selectClassPage(
                trimmedKeyword, trimmedCollege, trimmedCourseType, hasSeat, isFull, offset, safeSize);
        return PageResult.of(records, total, safePage, safeSize);
    }

    public TeachingClassDetailResponse getClassDetail(Long classId) {
        TeachingClassSummaryResponse summary = teachingClassMapper.selectClassSummaryById(classId);
        if (summary == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "教学班不存在：" + classId);
        }

        List<ClassMeeting> meetings = classMeetingMapper.selectByClassId(classId);
        List<TeachingClassDetailResponse.MeetingInfo> meetingInfos = meetings.stream()
                .map(m -> TeachingClassDetailResponse.MeetingInfo.builder()
                        .seq(m.getSeq())
                        .weekday(m.getWeekday())
                        .weekdayText(toWeekdayText(m.getWeekday()))
                        .weekMask(m.getWeekMask())
                        .periodMask(m.getPeriodMask())
                        .weekText(m.getWeekText())
                        .periodText(m.getPeriodText())
                        .timeText(m.getTimeText())
                        .location(m.getLocation())
                        .build())
                .toList();

        return TeachingClassDetailResponse.builder()
                .id(summary.getId())
                .jxbmc(summary.getJxbmc())
                .courseCode(summary.getCourseCode())
                .courseName(summary.getCourseName())
                .teacher(summary.getTeacher())
                .teachingTeam(summary.getTeachingTeam())
                .college(summary.getCollege())
                .credits(summary.getCredits())
                .courseType(summary.getCourseType())
                .capacity(summary.getCapacity())
                .enrolledCount(summary.getEnrolledCount())
                .pendingReleaseCount(summary.getPendingReleaseCount())
                .availableCount(summary.getAvailableCount())
                .restrictionText(summary.getRestrictionText())
                .gradeText(summary.getGradeText())
                .meetings(meetingInfos)
                .build();
    }

    public static String toWeekdayText(Integer weekday) {
        if (weekday == null || weekday == 0) {
            return "时间待定";
        }
        return switch (weekday) {
            case 1 -> "周一";
            case 2 -> "周二";
            case 3 -> "周三";
            case 4 -> "周四";
            case 5 -> "周五";
            case 6 -> "周六";
            case 7 -> "周日";
            default -> "未知";
        };
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}

package com.example.coursesys.service.concurrency;

import com.example.coursesys.common.api.ErrorCode;
import com.example.coursesys.common.exception.BusinessException;
import com.example.coursesys.concurrency.LockRegistry;
import com.example.coursesys.concurrency.PhaseGuard;
import com.example.coursesys.concurrency.StudentScheduleCache;
import com.example.coursesys.dto.response.EnrollmentView;
import com.example.coursesys.dto.response.EnrollmentWithdrawResponse;
import com.example.coursesys.dto.response.ScheduleItemView;
import com.example.coursesys.entity.ClassMeeting;
import com.example.coursesys.entity.Course;
import com.example.coursesys.entity.Enrollment;
import com.example.coursesys.entity.SelectionCampaign;
import com.example.coursesys.entity.SelectionRound;
import com.example.coursesys.entity.TeachingClass;
import com.example.coursesys.enums.CampaignState;
import com.example.coursesys.enums.EnrollmentSource;
import com.example.coursesys.enums.EnrollmentStatus;
import com.example.coursesys.enums.RoundState;
import com.example.coursesys.mapper.ClassMeetingMapper;
import com.example.coursesys.mapper.CourseMapper;
import com.example.coursesys.mapper.EnrollmentMapper;
import com.example.coursesys.mapper.TeachingClassMapper;
import com.example.coursesys.service.selection.SelectionStateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 退课、我的课程与课表查询。
 */
@Service
@RequiredArgsConstructor
public class EnrollmentServiceImpl implements EnrollmentService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final SelectionStateService stateService;
    private final EnrollmentMapper enrollmentMapper;
    private final TeachingClassMapper teachingClassMapper;
    private final ClassMeetingMapper classMeetingMapper;
    private final CourseMapper courseMapper;
    private final StudentScheduleCache studentScheduleCache;
    private final PhaseGuard phaseGuard;
    private final LockRegistry lockRegistry;
    private final TransactionTemplate transactionTemplate;

    @Override
    public List<EnrollmentView> listEnrollments(long studentId) {
        return phaseGuard.withReadLock(() -> {
            List<Enrollment> enrollments = new ArrayList<>(enrollmentMapper.selectByStudent(studentId));
            enrollments.sort(Comparator
                    .comparingInt((Enrollment e) ->
                            e.getStatus() == EnrollmentStatus.CONFIRMED ? 0 : 1)
                    .thenComparing(Enrollment::getId, Comparator.reverseOrder()));

            List<EnrollmentView> views = new ArrayList<>();
            for (Enrollment enrollment : enrollments) {
                SelectionRound round = stateService.requireRoundById(enrollment.getRoundId());
                if (!isVisible(enrollment, round)) {
                    continue;
                }
                TeachingClass teachingClass = teachingClassMapper.selectById(enrollment.getClassId());
                if (teachingClass == null) {
                    continue;
                }
                Course course = courseMapper.selectByKch(enrollment.getCourseCode());
                views.add(new EnrollmentView(
                        enrollment.getId(),
                        enrollment.getClassId(),
                        enrollment.getCourseCode(),
                        course == null ? null : course.getKcmc(),
                        teachingClass.getJxbmc(),
                        teachingClass.getZjs(),
                        round.getRoundNo(),
                        enrollment.getSource(),
                        enrollment.getStatus(),
                        enrollment.getWithdrawalMode(),
                        toOffset(enrollment.getWithdrawnAt())));
            }
            return views;
        });
    }

    @Override
    public EnrollmentWithdrawResponse withdraw(long studentId, long enrollmentId) {
        if (enrollmentId <= 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "enrollmentId 必须为正整数");
        }
        return phaseGuard.withReadLock(() -> {
            Enrollment initial = enrollmentMapper.selectById(enrollmentId);
            if (initial == null || initial.getStudentId() == null
                    || initial.getStudentId() != studentId) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "选课记录不存在");
            }
            long classId = initial.getClassId();

            return lockRegistry.withStudentLock(studentId, () ->
                    lockRegistry.withClassLock(classId, () -> {
                        EnrollmentWithdrawResponse response = transactionTemplate.execute(status ->
                                doWithdraw(studentId, enrollmentId));
                        // 第 3 轮退课和 1/2 轮退课都需要从学生课表快照中移除。
                        studentScheduleCache.removeCourse(studentId, classId);
                        return response;
                    }));
        });
    }

    private EnrollmentWithdrawResponse doWithdraw(long studentId, long enrollmentId) {
        Enrollment enrollment = enrollmentMapper.selectById(enrollmentId);
        if (enrollment == null || enrollment.getStudentId() == null
                || enrollment.getStudentId() != studentId
                || enrollment.getStatus() != EnrollmentStatus.CONFIRMED) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "选课记录不存在或已退课");
        }

        SelectionCampaign campaign = stateService.requireCurrentCampaign();
        if (!CampaignState.RUNNING.name().equals(campaign.getState())
                || campaign.getCurrentRound() == null) {
            throw new BusinessException(ErrorCode.ROUND_NOT_OPEN, "当前活动不允许退课");
        }
        SelectionRound currentRound =
                stateService.requireRound(campaign.getId(), campaign.getCurrentRound());
        int currentRoundNo = campaign.getCurrentRound();
        RoundState roundState = currentRound.getState();

        boolean immediate = (currentRoundNo == 1 && roundState == RoundState.PUBLISHED)
                || (currentRoundNo == 2
                && (roundState == RoundState.BIDDING || roundState == RoundState.PUBLISHED));
        boolean pending = currentRoundNo == 3 && roundState == RoundState.GRABBING;
        if (!immediate && !pending) {
            throw new BusinessException(ErrorCode.ROUND_NOT_OPEN, "当前轮次不允许退课");
        }

        long classId = enrollment.getClassId();
        LocalDateTime now = LocalDateTime.now();
        String result;
        String message;
        if (pending) {
            if (enrollmentMapper.updateWithdrawnPending(enrollmentId, now) != 1) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "选课记录不存在或已退课");
            }
            if (teachingClassMapper.moveEnrolledToPending(classId) != 1) {
                throw new BusinessException(ErrorCode.INTERNAL_ERROR, "教学班名额计数更新失败");
            }
            result = "PENDING_RELEASE";
            message = "退课成功，名额已进入待释放池，等待教务模拟 12:00 放号";
        } else {
            if (enrollmentMapper.updateWithdrawnImmediate(enrollmentId, now) != 1) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "选课记录不存在或已退课");
            }
            if (teachingClassMapper.decrementEnrolledCount(classId) != 1) {
                throw new BusinessException(ErrorCode.INTERNAL_ERROR, "教学班名额计数更新失败");
            }
            result = "IMMEDIATE";
            message = "退课成功，名额已立即释放";
        }

        TeachingClass updated = teachingClassMapper.selectById(classId);
        if (updated == null) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "教学班不存在");
        }
        return new EnrollmentWithdrawResponse(enrollmentId, result,
                safeInt(updated.getAvailableCount()),
                safeInt(updated.getPendingReleaseCount()),
                message);
    }

    @Override
    public List<ScheduleItemView> listSchedule(long studentId) {
        return phaseGuard.withReadLock(() -> {
            List<Enrollment> enrollments = enrollmentMapper.selectByStudent(studentId);
            List<ScheduleItemView> result = new ArrayList<>();
            for (Enrollment enrollment : enrollments) {
                if (enrollment.getStatus() != EnrollmentStatus.CONFIRMED) {
                    continue;
                }
                SelectionRound round = stateService.requireRoundById(enrollment.getRoundId());
                if (!isVisible(enrollment, round)) {
                    continue;
                }
                TeachingClass teachingClass = teachingClassMapper.selectById(enrollment.getClassId());
                if (teachingClass == null) {
                    continue;
                }
                Course course = courseMapper.selectByKch(enrollment.getCourseCode());
                List<ClassMeeting> meetings =
                        classMeetingMapper.selectByClassId(enrollment.getClassId());
                List<ScheduleItemView.MeetingView> meetingViews = new ArrayList<>(meetings.size());
                for (ClassMeeting meeting : meetings) {
                    meetingViews.add(new ScheduleItemView.MeetingView(
                            meeting.getWeekday(),
                            weekdayText(meeting.getWeekday()),
                            meeting.getWeekMask(),
                            meeting.getPeriodMask(),
                            meeting.getWeekText(),
                            meeting.getPeriodText(),
                            meeting.getTimeText(),
                            meeting.getLocation()));
                }
                result.add(new ScheduleItemView(
                        enrollment.getClassId(),
                        enrollment.getCourseCode(),
                        course == null ? null : course.getKcmc(),
                        teachingClass.getJxbmc(),
                        teachingClass.getZjs(),
                        meetingViews));
            }
            return result;
        });
    }

    private static boolean isVisible(Enrollment enrollment, SelectionRound round) {
        if (enrollment.getSource() == EnrollmentSource.FCFS) {
            return true;
        }
        return round.getState() == RoundState.PUBLISHED;
    }

    private static String weekdayText(Integer weekday) {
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
            default -> "时间待定";
        };
    }

    private static OffsetDateTime toOffset(LocalDateTime time) {
        return time == null ? null : time.atZone(ZONE).toOffsetDateTime();
    }

    private static int safeInt(Integer value) {
        return value == null ? 0 : value;
    }
}

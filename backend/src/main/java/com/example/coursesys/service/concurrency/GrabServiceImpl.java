package com.example.coursesys.service.concurrency;

import com.example.coursesys.common.api.ErrorCode;
import com.example.coursesys.common.exception.BusinessException;
import com.example.coursesys.concurrency.LockRegistry;
import com.example.coursesys.concurrency.PhaseGuard;
import com.example.coursesys.concurrency.SeatTable;
import com.example.coursesys.concurrency.StudentScheduleCache;
import com.example.coursesys.dto.response.GrabResponse;
import com.example.coursesys.entity.ClassMeeting;
import com.example.coursesys.entity.Enrollment;
import com.example.coursesys.entity.SelectionCampaign;
import com.example.coursesys.entity.SelectionRound;
import com.example.coursesys.entity.TeachingClass;
import com.example.coursesys.enums.CampaignState;
import com.example.coursesys.enums.EnrollmentSource;
import com.example.coursesys.enums.EnrollmentStatus;
import com.example.coursesys.enums.RoundState;
import com.example.coursesys.mapper.ClassMeetingMapper;
import com.example.coursesys.mapper.EnrollmentMapper;
import com.example.coursesys.mapper.TeachingClassMapper;
import com.example.coursesys.service.selection.SelectionStateService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 第三轮实时抢课：内存余量判断、学生课表冲突判断、数据库条件占座和最终补偿。
 */
@Service
@RequiredArgsConstructor
public class GrabServiceImpl implements GrabService {

    private final SelectionStateService stateService;
    private final TeachingClassMapper teachingClassMapper;
    private final ClassMeetingMapper classMeetingMapper;
    private final EnrollmentMapper enrollmentMapper;
    private final SeatTable seatTable;
    private final StudentScheduleCache studentScheduleCache;
    private final SelectionSnapshotManager snapshotManager;
    private final PhaseGuard phaseGuard;
    private final LockRegistry lockRegistry;
    private final TransactionTemplate transactionTemplate;

    @Override
    public GrabResponse grab(long studentId, long classId) {
        if (classId <= 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "classId 必须为正整数");
        }
        ensureSeatSnapshot();

        return phaseGuard.withReadLock(() ->
                lockRegistry.withStudentLock(studentId, () -> {
                    SelectionCampaign campaign = stateService.requireCurrentCampaign();
                    requireGrabbingRound(campaign);

                    Enrollment alreadyEnrolled =
                            enrollmentMapper.selectActiveByStudentAndClass(studentId, classId);
                    if (alreadyEnrolled != null) {
                        return new GrabResponse(classId, alreadyEnrolled.getId(),
                                "ALREADY_ENROLLED", true, seatTable.available(classId));
                    }

                    TeachingClass teachingClass = teachingClassMapper.selectById(classId);
                    if (teachingClass == null) {
                        throw new BusinessException(ErrorCode.NOT_FOUND, "教学班不存在");
                    }
                    String courseCode = teachingClass.getKch();
                    if (enrollmentMapper.selectActiveByStudentAndCourse(studentId, courseCode) != null) {
                        throw new BusinessException(ErrorCode.COURSE_DUPLICATE,
                                "已确认该课程");
                    }

                    List<ClassMeeting> candidateMeetings =
                            classMeetingMapper.selectByClassId(classId);
                    ensureStudentScheduleLoaded(studentId);
                    if (studentScheduleCache.hasTimeConflict(studentId, candidateMeetings)) {
                        throw new BusinessException(ErrorCode.TIME_CONFLICT);
                    }

                    Integer acquired = lockRegistry.withClassLock(classId,
                            () -> seatTable.tryAcquire(classId));
                    if (acquired == null || acquired < 0) {
                        throw new BusinessException(ErrorCode.CLASS_FULL);
                    }

                    Long enrollmentId;
                    try {
                        enrollmentId = transactionTemplate.execute(status -> {
                            SelectionCampaign latestCampaign = stateService.requireCurrentCampaign();
                            SelectionRound latestRound = requireGrabbingRound(latestCampaign);

                            if (enrollmentMapper.selectActiveByStudentAndClass(
                                    studentId, classId) != null) {
                                throw new BusinessException(ErrorCode.ALREADY_ENROLLED,
                                        "已经选上该教学班");
                            }
                            if (enrollmentMapper.selectActiveByStudentAndCourse(
                                    studentId, courseCode) != null) {
                                throw new BusinessException(ErrorCode.COURSE_DUPLICATE,
                                        "已确认该课程");
                            }
                            if (teachingClassMapper.incrementEnrolledCount(classId) != 1) {
                                throw new BusinessException(ErrorCode.CLASS_FULL);
                            }

                            Enrollment enrollment = new Enrollment();
                            enrollment.setStudentId(studentId);
                            enrollment.setClassId(classId);
                            enrollment.setCourseCode(courseCode);
                            enrollment.setRoundId(latestRound.getId());
                            enrollment.setSource(EnrollmentSource.FCFS);
                            enrollment.setStatus(EnrollmentStatus.CONFIRMED);
                            try {
                                enrollmentMapper.insert(enrollment);
                            } catch (DuplicateKeyException ex) {
                                throw new BusinessException(ErrorCode.COURSE_DUPLICATE,
                                        "已确认该课程");
                            }
                            return enrollment.getId();
                        });
                    } catch (RuntimeException ex) {
                        // 数据库事务失败或最终重复校验失败，回补内存名额后再抛出。
                        lockRegistry.withClassLock(classId, () -> seatTable.release(classId, 1));
                        throw ex;
                    }

                    studentScheduleCache.addCourse(studentId, classId, candidateMeetings);
                    return new GrabResponse(classId, enrollmentId, "SUCCESS", false,
                            seatTable.available(classId));
                }));
    }

    private SelectionRound requireGrabbingRound(SelectionCampaign campaign) {
        if (!CampaignState.RUNNING.name().equals(campaign.getState())
                || campaign.getCurrentRound() == null
                || campaign.getCurrentRound() != 3) {
            throw new BusinessException(ErrorCode.ROUND_NOT_OPEN);
        }
        SelectionRound round = stateService.requireRound(campaign.getId(), 3);
        if (round.getState() != RoundState.GRABBING) {
            throw new BusinessException(ErrorCode.ROUND_NOT_OPEN);
        }
        return round;
    }

    private void ensureSeatSnapshot() {
        if (seatTable.isInitialized()) {
            return;
        }
        phaseGuard.withWriteLock(() -> {
            if (!seatTable.isInitialized() && isRound3Grabbing()) {
                snapshotManager.initializeRound3Snapshots();
            }
        });
    }

    private boolean isRound3Grabbing() {
        SelectionCampaign campaign = stateService.requireCurrentCampaign();
        if (!CampaignState.RUNNING.name().equals(campaign.getState())
                || campaign.getCurrentRound() == null
                || campaign.getCurrentRound() != 3) {
            return false;
        }
        SelectionRound round = stateService.requireRound(campaign.getId(), 3);
        return round.getState() == RoundState.GRABBING;
    }

    private void ensureStudentScheduleLoaded(long studentId) {
        if (studentScheduleCache.isLoaded(studentId)) {
            return;
        }
        Map<Long, List<ClassMeeting>> byClass = new HashMap<>();
        for (Enrollment enrollment : enrollmentMapper.selectByStudent(studentId)) {
            if (enrollment.getStatus() == EnrollmentStatus.CONFIRMED) {
                byClass.put(enrollment.getClassId(),
                        classMeetingMapper.selectByClassId(enrollment.getClassId()));
            }
        }
        studentScheduleCache.setStudentSchedule(studentId, byClass);
    }
}

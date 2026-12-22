package com.example.coursesys.service.selection;

import com.example.coursesys.common.api.ErrorCode;
import com.example.coursesys.common.exception.BusinessException;
import com.example.coursesys.concurrency.LockRegistry;
import com.example.coursesys.concurrency.PhaseGuard;
import com.example.coursesys.concurrency.TimeConflictChecker;
import com.example.coursesys.dto.request.SubmitBidRequest;
import com.example.coursesys.dto.request.UpdateBidRequest;
import com.example.coursesys.dto.response.BidResponse;
import com.example.coursesys.dto.response.BidView;
import com.example.coursesys.dto.response.BidWithdrawResponse;
import com.example.coursesys.entity.Bid;
import com.example.coursesys.entity.ClassMeeting;
import com.example.coursesys.entity.SelectionCampaign;
import com.example.coursesys.entity.SelectionRound;
import com.example.coursesys.entity.StudentRoundAccount;
import com.example.coursesys.entity.TeachingClass;
import com.example.coursesys.enums.BidStatus;
import com.example.coursesys.enums.CampaignState;
import com.example.coursesys.enums.RoundState;
import com.example.coursesys.mapper.BidMapper;
import com.example.coursesys.mapper.ClassMeetingMapper;
import com.example.coursesys.mapper.EnrollmentMapper;
import com.example.coursesys.mapper.StudentRoundAccountMapper;
import com.example.coursesys.mapper.TeachingClassMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 第 1/2 轮志愿与意愿值服务实现。
 */
@Service
@RequiredArgsConstructor
public class BidServiceImpl implements BidService {

    private final SelectionStateService stateService;
    private final BidMapper bidMapper;
    private final TeachingClassMapper teachingClassMapper;
    private final ClassMeetingMapper classMeetingMapper;
    private final EnrollmentMapper enrollmentMapper;
    private final StudentRoundAccountMapper accountMapper;
    private final PhaseGuard phaseGuard;
    private final LockRegistry lockRegistry;
    private final TimeConflictChecker timeConflictChecker;
    private final TransactionTemplate transactionTemplate;

    @Override
    public BidResponse submitBid(long studentId, SubmitBidRequest request) {
        validateSubmit(request);
        int roundNo = request.roundNo();
        int points = request.points();
        long classId = request.classId();

        return phaseGuard.withReadLock(() ->
                lockRegistry.withStudentLock(studentId, () ->
                        transactionTemplate.execute(status -> {
                            SelectionCampaign campaign = stateService.requireCurrentCampaign();
                            SelectionRound round = requireBiddingRound(campaign, roundNo);

                            TeachingClass teachingClass = teachingClassMapper.selectById(classId);
                            if (teachingClass == null) {
                                throw new BusinessException(ErrorCode.NOT_FOUND, "教学班不存在");
                            }
                            String courseCode = teachingClass.getKch();

                            if (enrollmentMapper.selectActiveByStudentAndCourse(studentId, courseCode) != null) {
                                throw new BusinessException(ErrorCode.COURSE_DUPLICATE,
                                        "已确认该课程，不能重复投点");
                            }
                            if (bidMapper.countActiveByRoundAndStudentAndCourse(
                                    round.getId(), studentId, courseCode) > 0) {
                                throw new BusinessException(ErrorCode.COURSE_DUPLICATE,
                                        "本轮已有该课程的有效志愿");
                            }

                            List<ClassMeeting> candidateMeetings =
                                    classMeetingMapper.selectByClassId(classId);
                            List<ClassMeeting> confirmedMeetings =
                                    classMeetingMapper.selectByStudentActiveEnrollments(studentId);
                            List<ClassMeeting> activeBidMeetings =
                                    classMeetingMapper.selectByStudentActiveBids(round.getId(), studentId);
                            if (timeConflictChecker.conflicts(confirmedMeetings, candidateMeetings)
                                    || timeConflictChecker.conflicts(activeBidMeetings, candidateMeetings)) {
                                throw new BusinessException(ErrorCode.TIME_CONFLICT);
                            }

                            StudentRoundAccount account =
                                    accountMapper.selectByRoundAndStudent(round.getId(), studentId);
                            if (account == null) {
                                throw new BusinessException(ErrorCode.ROUND_NOT_OPEN,
                                        "本轮意愿值账户不存在，请确认轮次已开始");
                            }
                            int total = safeInt(account.getTotalPoints());
                            int used = safeInt(account.getUsedPoints());
                            if (used + points > total) {
                                throw new BusinessException(ErrorCode.INSUFFICIENT_POINTS);
                            }
                            if (accountMapper.adjustUsedPoints(round.getId(), studentId, points) != 1) {
                                throw new BusinessException(ErrorCode.INSUFFICIENT_POINTS);
                            }

                            Bid bid = new Bid();
                            bid.setRoundId(round.getId());
                            bid.setStudentId(studentId);
                            bid.setClassId(classId);
                            bid.setCourseCode(courseCode);
                            bid.setPoints(points);
                            bid.setStatus(BidStatus.ACTIVE);
                            try {
                                bidMapper.insert(bid);
                            } catch (DuplicateKeyException ex) {
                                throw new BusinessException(ErrorCode.COURSE_DUPLICATE,
                                        "本轮已有该课程的有效志愿");
                            }

                            return new BidResponse(bid.getId(), roundNo, classId, courseCode,
                                    points, total - used - points, BidStatus.ACTIVE);
                        })));
    }

    @Override
    public BidResponse updateBid(long studentId, long bidId, UpdateBidRequest request) {
        validatePoints(request == null ? null : request.points());
        int newPoints = request.points();

        return phaseGuard.withReadLock(() ->
                lockRegistry.withStudentLock(studentId, () ->
                        transactionTemplate.execute(status -> {
                            Bid bid = bidMapper.selectById(bidId);
                            requireOwnedActiveBid(bid, studentId);

                            SelectionCampaign campaign = stateService.requireCurrentCampaign();
                            SelectionRound round = requireCurrentBiddingRound(campaign, bid.getRoundId());

                            StudentRoundAccount account =
                                    accountMapper.selectByRoundAndStudent(round.getId(), studentId);
                            if (account == null) {
                                throw new BusinessException(ErrorCode.ROUND_NOT_OPEN,
                                        "本轮意愿值账户不存在");
                            }

                            int oldPoints = safeInt(bid.getPoints());
                            int delta = newPoints - oldPoints;
                            int total = safeInt(account.getTotalPoints());
                            int used = safeInt(account.getUsedPoints());
                            if (used + delta < 0 || used + delta > total) {
                                throw new BusinessException(ErrorCode.INSUFFICIENT_POINTS);
                            }
                            if (delta != 0) {
                                if (accountMapper.adjustUsedPoints(round.getId(), studentId, delta) != 1) {
                                    throw new BusinessException(ErrorCode.INSUFFICIENT_POINTS);
                                }
                                if (bidMapper.updatePoints(bid.getId(), newPoints) != 1) {
                                    throw new BusinessException(ErrorCode.BID_NOT_FOUND);
                                }
                            }

                            return new BidResponse(bid.getId(), round.getRoundNo(), bid.getClassId(),
                                    bid.getCourseCode(), newPoints, total - used - delta,
                                    BidStatus.ACTIVE);
                        })));
    }

    @Override
    public BidWithdrawResponse withdrawBid(long studentId, long bidId) {
        return phaseGuard.withReadLock(() ->
                lockRegistry.withStudentLock(studentId, () ->
                        transactionTemplate.execute(status -> {
                            Bid bid = bidMapper.selectById(bidId);
                            requireOwnedActiveBid(bid, studentId);

                            SelectionCampaign campaign = stateService.requireCurrentCampaign();
                            SelectionRound round = requireCurrentBiddingRound(campaign, bid.getRoundId());
                            StudentRoundAccount account =
                                    accountMapper.selectByRoundAndStudent(round.getId(), studentId);
                            if (account == null) {
                                throw new BusinessException(ErrorCode.ROUND_NOT_OPEN,
                                        "本轮意愿值账户不存在");
                            }

                            int points = safeInt(bid.getPoints());
                            if (bidMapper.updateWithdrawn(bid.getId(), LocalDateTime.now()) != 1) {
                                throw new BusinessException(ErrorCode.BID_NOT_FOUND);
                            }
                            if (accountMapper.adjustUsedPoints(round.getId(), studentId, -points) != 1) {
                                throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                                        "返还意愿值失败");
                            }

                            int remaining = safeInt(account.getTotalPoints())
                                    - (safeInt(account.getUsedPoints()) - points);
                            return new BidWithdrawResponse(bid.getId(), BidStatus.WITHDRAWN,
                                    remaining);
                        })));
    }

    @Override
    public List<BidView> listBids(long studentId, int roundNo) {
        validateViewRoundNo(roundNo);
        return phaseGuard.withReadLock(() -> {
            SelectionCampaign campaign = stateService.requireCurrentCampaign();
            SelectionRound round = stateService.requireRound(campaign.getId(), roundNo);
            if (round.getState() == RoundState.DRAWN) {
                throw new BusinessException(ErrorCode.RESULT_NOT_PUBLISHED);
            }
            if (round.getState() == RoundState.NOT_STARTED) {
                throw new BusinessException(ErrorCode.ROUND_NOT_OPEN);
            }
            return bidMapper.selectViewsByRoundAndStudent(round.getId(), studentId);
        });
    }

    @Override
    public List<BidView> listResults(long studentId, int roundNo) {
        validateViewRoundNo(roundNo);
        return phaseGuard.withReadLock(() -> {
            SelectionCampaign campaign = stateService.requireCurrentCampaign();
            SelectionRound round = stateService.requireRound(campaign.getId(), roundNo);
            if (round.getState() == RoundState.DRAWN) {
                throw new BusinessException(ErrorCode.RESULT_NOT_PUBLISHED);
            }
            if (round.getState() != RoundState.PUBLISHED) {
                throw new BusinessException(ErrorCode.ROUND_NOT_OPEN);
            }
            return bidMapper.selectViewsByRoundAndStudent(round.getId(), studentId);
        });
    }

    private SelectionRound requireBiddingRound(SelectionCampaign campaign, int roundNo) {
        if (!CampaignState.RUNNING.name().equals(campaign.getState())
                || campaign.getCurrentRound() == null
                || campaign.getCurrentRound() != roundNo) {
            throw new BusinessException(ErrorCode.ROUND_NOT_OPEN);
        }
        SelectionRound round = stateService.requireRound(campaign.getId(), roundNo);
        if (round.getState() != RoundState.BIDDING) {
            throw new BusinessException(ErrorCode.ROUND_NOT_OPEN);
        }
        return round;
    }

    private SelectionRound requireCurrentBiddingRound(SelectionCampaign campaign, Long roundId) {
        SelectionRound round = stateService.requireRoundById(roundId);
        if (!CampaignState.RUNNING.name().equals(campaign.getState())
                || campaign.getCurrentRound() == null
                || !Objects.equals(campaign.getCurrentRound(), round.getRoundNo())
                || round.getState() != RoundState.BIDDING) {
            throw new BusinessException(ErrorCode.ROUND_NOT_OPEN);
        }
        return round;
    }

    private static void requireOwnedActiveBid(Bid bid, long studentId) {
        if (bid == null || bid.getStudentId() == null || bid.getStudentId() != studentId
                || bid.getStatus() != BidStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.BID_NOT_FOUND);
        }
    }

    private static void validateSubmit(SubmitBidRequest request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "请求体不能为空");
        }
        validateViewRoundNo(request.roundNo() == null ? 0 : request.roundNo());
        if (request.classId() == null || request.classId() <= 0) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "classId 必须为正整数");
        }
        validatePoints(request.points());
    }

    private static void validateViewRoundNo(int roundNo) {
        if (roundNo != 1 && roundNo != 2) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "roundNo 必须为 1 或 2");
        }
    }

    private static void validatePoints(Integer points) {
        if (points == null || points < 1 || points > 100) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "points 必须在 1–100 之间");
        }
    }

    private static int safeInt(Integer value) {
        return value == null ? 0 : value;
    }
}

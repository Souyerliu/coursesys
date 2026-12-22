package com.example.coursesys.service.lottery;

import com.example.coursesys.common.api.ErrorCode;
import com.example.coursesys.common.exception.BusinessException;
import com.example.coursesys.entity.Bid;
import com.example.coursesys.entity.Enrollment;
import com.example.coursesys.entity.SelectionCampaign;
import com.example.coursesys.entity.SelectionRound;
import com.example.coursesys.entity.TeachingClass;
import com.example.coursesys.enums.BidStatus;
import com.example.coursesys.enums.CampaignState;
import com.example.coursesys.enums.EnrollmentSource;
import com.example.coursesys.enums.EnrollmentStatus;
import com.example.coursesys.enums.RoundState;
import com.example.coursesys.mapper.BidMapper;
import com.example.coursesys.mapper.EnrollmentMapper;
import com.example.coursesys.mapper.StudentRoundAccountMapper;
import com.example.coursesys.mapper.TeachingClassMapper;
import com.example.coursesys.service.selection.SelectionStateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 加权无放回抽签实现，由 {@code RoundServiceImpl#drawRound} 在阶段写锁和事务中调用。
 */
@Service
@RequiredArgsConstructor
public class LotteryServiceImpl implements LotteryService {

    private static final double MIN_U = Double.MIN_VALUE;

    private final SelectionStateService stateService;
    private final BidMapper bidMapper;
    private final TeachingClassMapper teachingClassMapper;
    private final EnrollmentMapper enrollmentMapper;
    private final StudentRoundAccountMapper accountMapper;

    @Override
    public LotteryDrawResult draw(int roundNo) {
        if (roundNo != 1 && roundNo != 2) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "抽签只支持第 1、2 轮");
        }
        SelectionCampaign campaign = stateService.requireCurrentCampaign();
        SelectionRound round = stateService.requireRound(campaign.getId(), roundNo);
        if (!CampaignState.RUNNING.name().equals(campaign.getState())
                || round.getState() != RoundState.CLOSED) {
            throw new BusinessException(ErrorCode.ROUND_STATE_CONFLICT,
                    "只有活动进行中且轮次为 CLOSED 时才能抽签");
        }

        long bidCount = 0;
        long winnerCount = 0;
        long loserCount = 0;

        for (Long classId : bidMapper.selectActiveClassIdsByRound(round.getId())) {
            TeachingClass teachingClass = teachingClassMapper.selectById(classId);
            if (teachingClass == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "教学班不存在：" + classId);
            }
            List<Bid> bids = bidMapper.selectActiveByRoundAndClass(round.getId(), classId);
            if (bids.isEmpty()) {
                continue;
            }

            int available = safeInt(teachingClass.getCapacity())
                    - safeInt(teachingClass.getEnrolledCount())
                    - safeInt(teachingClass.getPendingReleaseCount());
            int k = Math.max(0, Math.min(available, bids.size()));

            List<WeightedBid> weighted = new ArrayList<>(bids.size());
            for (Bid bid : bids) {
                int weight = Math.max(1, safeInt(bid.getPoints()));
                double u = ThreadLocalRandom.current().nextDouble();
                double key = weightedKey(weight, u);
                weighted.add(new WeightedBid(bid, key));
            }
            weighted.sort(Comparator.comparingDouble(WeightedBid::key));

            int classWinners = 0;
            for (int rank = 0; rank < weighted.size(); rank++) {
                Bid bid = weighted.get(rank).bid();
                boolean win = rank < k;
                BidStatus status = win ? BidStatus.WON : BidStatus.LOST;
                if (bidMapper.updateResult(bid.getId(), safeInt(bid.getPoints()), rank + 1,
                        status) != 1) {
                    throw new BusinessException(ErrorCode.INTERNAL_ERROR, "更新志愿抽签结果失败");
                }
                bidCount++;
                if (win) {
                    winnerCount++;
                    classWinners++;
                    Enrollment enrollment = new Enrollment();
                    enrollment.setStudentId(bid.getStudentId());
                    enrollment.setClassId(classId);
                    enrollment.setCourseCode(bid.getCourseCode());
                    enrollment.setRoundId(round.getId());
                    enrollment.setSource(EnrollmentSource.LOTTERY);
                    enrollment.setStatus(EnrollmentStatus.CONFIRMED);
                    enrollmentMapper.insert(enrollment);
                } else {
                    loserCount++;
                    if (accountMapper.adjustUsedPoints(round.getId(), bid.getStudentId(),
                            -safeInt(bid.getPoints())) != 1) {
                        throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                                "落选志愿意愿值返还失败");
                    }
                }
            }

            if (classWinners > 0
                    && teachingClassMapper.incrementEnrolledCountBy(classId, classWinners) != 1) {
                throw new BusinessException(ErrorCode.INTERNAL_ERROR, "教学班已占名额更新失败");
            }
        }

        return new LotteryDrawResult(bidCount, winnerCount, loserCount);
    }

    private static int safeInt(Integer value) {
        return value == null ? 0 : value;
    }

    /**
     * {@code key = -ln(u) / w}；key 越小优先级越高，等价于 Efraimidis-Spirakis 的
     * {@code u^(1/w)} 从大到小排序。
     */
    static double weightedKey(int weight, double u) {
        int safeWeight = Math.max(1, weight);
        double safeU = u <= 0.0d ? MIN_U : u;
        return -Math.log(safeU) / safeWeight;
    }

    private record WeightedBid(Bid bid, double key) {
    }
}

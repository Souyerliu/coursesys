package com.example.coursesys.service.selection;

import com.example.coursesys.common.api.ErrorCode;
import com.example.coursesys.common.exception.BusinessException;
import com.example.coursesys.concurrency.PhaseGuard;
import com.example.coursesys.dto.response.DrawResponse;
import com.example.coursesys.dto.response.RoundActionResponse;
import com.example.coursesys.entity.SelectionCampaign;
import com.example.coursesys.entity.SelectionRound;
import com.example.coursesys.enums.CampaignState;
import com.example.coursesys.enums.RoundAction;
import com.example.coursesys.enums.RoundState;
import com.example.coursesys.mapper.CourseMapper;
import com.example.coursesys.mapper.SelectionCampaignMapper;
import com.example.coursesys.mapper.SelectionRoundMapper;
import com.example.coursesys.mapper.StudentRoundAccountMapper;
import com.example.coursesys.service.audit.AdminAuditService;
import com.example.coursesys.service.concurrency.SelectionSnapshotManager;
import com.example.coursesys.service.lottery.LotteryDrawResult;
import com.example.coursesys.service.lottery.LotteryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 手动推进活动与轮次状态，并把状态变化、审计和内存快照放在同一把写锁内完成。
 */
@Service
@RequiredArgsConstructor
public class RoundServiceImpl implements RoundService {

    private final SelectionStateService stateService;
    private final SelectionCampaignMapper campaignMapper;
    private final SelectionRoundMapper roundMapper;
    private final StudentRoundAccountMapper accountMapper;
    private final CourseMapper courseMapper;
    private final AdminAuditService auditService;
    private final PhaseGuard phaseGuard;
    private final TransactionTemplate transactionTemplate;
    private final LotteryService lotteryService;
    private final SelectionSnapshotManager snapshotManager;

    @Override
    public RoundActionResponse startRound(int roundNo, long operatorId) {
        validateRoundNo(roundNo);
        return phaseGuard.withWriteLock(() -> {
            boolean[] snapshotsInitialized = {false};
            try {
                return transactionTemplate.execute(status -> {
                    SelectionCampaign campaign = stateService.requireCurrentCampaign();
                    List<SelectionRound> rounds = stateService.requireRounds(campaign);
                    RoundStateMachine.State current = toState(campaign, rounds);
                    RoundStateMachine.State next = apply(current, roundNo, RoundAction.START);

                    if (roundNo == 1 && courseMapper.countAll() == 0) {
                        throw new BusinessException(ErrorCode.ROUND_STATE_CONFLICT,
                                "课程数据尚未导入，不能开始第 1 轮");
                    }

                    SelectionRound round = findRound(rounds, roundNo);
                    campaignMapper.updateStateAndCurrentRound(campaign.getId(),
                            next.campaignState().name(), roundNo);

                    if (roundNo == 1 || roundNo == 2) {
                        int totalPoints = campaign.getWishPoints() == null
                                ? 100 : campaign.getWishPoints();
                        accountMapper.insertForAllStudents(round.getId(), totalPoints);
                    }

                    roundMapper.updateStateAndOpenedAt(round.getId(),
                            next.roundState(roundNo), LocalDateTime.now());

                    if (roundNo == 3) {
                        snapshotsInitialized[0] = true;
                        snapshotManager.initializeRound3Snapshots();
                    }

                    recordAudit(operatorId, "START_ROUND", roundNo,
                            detail(roundNo, next.roundState(roundNo), next.campaignState()));
                    return new RoundActionResponse(roundNo, next.roundState(roundNo),
                            next.campaignState());
                });
            } catch (RuntimeException ex) {
                if (snapshotsInitialized[0]) {
                    snapshotManager.clearRound3Snapshots();
                }
                throw ex;
            }
        });
    }

    @Override
    public RoundActionResponse closeRound(int roundNo, long operatorId) {
        validateRoundNo(roundNo);
        RoundActionResponse response = phaseGuard.withWriteLock(() ->
                transactionTemplate.execute(status -> {
                    SelectionCampaign campaign = stateService.requireCurrentCampaign();
                    List<SelectionRound> rounds = stateService.requireRounds(campaign);
                    RoundStateMachine.State current = toState(campaign, rounds);
                    RoundStateMachine.State next = apply(current, roundNo, RoundAction.CLOSE);

                    SelectionRound round = findRound(rounds, roundNo);
                    roundMapper.updateStateAndClosedAt(round.getId(),
                            next.roundState(roundNo), LocalDateTime.now());
                    campaignMapper.updateStateAndCurrentRound(campaign.getId(),
                            next.campaignState().name(), campaign.getCurrentRound());

                    recordAudit(operatorId, "CLOSE_ROUND", roundNo,
                            detail(roundNo, next.roundState(roundNo), next.campaignState()));
                    return new RoundActionResponse(roundNo, next.roundState(roundNo),
                            next.campaignState());
                }));

        if (roundNo == 3) {
            snapshotManager.clearRound3Snapshots();
        }
        return response;
    }

    @Override
    public RoundActionResponse publishRound(int roundNo, long operatorId) {
        validateRoundNo(roundNo);
        return phaseGuard.withWriteLock(() ->
                transactionTemplate.execute(status -> {
                    SelectionCampaign campaign = stateService.requireCurrentCampaign();
                    List<SelectionRound> rounds = stateService.requireRounds(campaign);
                    RoundStateMachine.State current = toState(campaign, rounds);
                    RoundStateMachine.State next = apply(current, roundNo, RoundAction.PUBLISH);

                    SelectionRound round = findRound(rounds, roundNo);
                    roundMapper.updateStateAndPublishedAt(round.getId(),
                            next.roundState(roundNo), LocalDateTime.now());
                    campaignMapper.updateStateAndCurrentRound(campaign.getId(),
                            next.campaignState().name(), campaign.getCurrentRound());

                    recordAudit(operatorId, "PUBLISH_ROUND", roundNo,
                            detail(roundNo, next.roundState(roundNo), next.campaignState()));
                    return new RoundActionResponse(roundNo, next.roundState(roundNo),
                            next.campaignState());
                }));
    }

    @Override
    public DrawResponse drawRound(int roundNo, long operatorId) {
        validateRoundNo(roundNo);
        return phaseGuard.withWriteLock(() ->
                transactionTemplate.execute(status -> {
                    SelectionCampaign campaign = stateService.requireCurrentCampaign();
                    List<SelectionRound> rounds = stateService.requireRounds(campaign);
                    RoundStateMachine.State current = toState(campaign, rounds);
                    RoundStateMachine.State next = apply(current, roundNo, RoundAction.DRAW);

                    SelectionRound round = findRound(rounds, roundNo);
                    // 抽签服务要求轮次仍为 CLOSED，因此先结算再落 DRAWN。
                    LotteryDrawResult result = lotteryService.draw(roundNo);
                    roundMapper.updateStateAndDrawnAt(round.getId(),
                            next.roundState(roundNo), LocalDateTime.now());

                    String detail = "{\"roundNo\":" + roundNo
                            + ",\"bidCount\":" + result.bidCount()
                            + ",\"winnerCount\":" + result.winnerCount()
                            + ",\"loserCount\":" + result.loserCount() + "}";
                    recordAudit(operatorId, "DRAW_ROUND", roundNo, detail);
                    return new DrawResponse(roundNo, next.roundState(roundNo),
                            result.bidCount(), result.winnerCount(), result.loserCount());
                }));
    }

    private RoundStateMachine.State apply(RoundStateMachine.State current,
                                          int roundNo,
                                          RoundAction action) {
        try {
            return RoundStateMachine.apply(current, roundNo, action);
        } catch (IllegalRoundTransitionException ex) {
            throw new BusinessException(ErrorCode.ROUND_STATE_CONFLICT, ex.getMessage());
        }
    }

    private RoundStateMachine.State toState(SelectionCampaign campaign,
                                            List<SelectionRound> rounds) {
        return new RoundStateMachine.State(CampaignState.valueOf(campaign.getState()),
                roundState(rounds, 1),
                roundState(rounds, 2),
                roundState(rounds, 3));
    }

    private RoundState roundState(List<SelectionRound> rounds, int roundNo) {
        return findRound(rounds, roundNo).getState();
    }

    private SelectionRound findRound(List<SelectionRound> rounds, int roundNo) {
        for (SelectionRound round : rounds) {
            if (round.getRoundNo() != null && round.getRoundNo() == roundNo) {
                return round;
            }
        }
        throw new BusinessException(ErrorCode.NOT_FOUND, "第 " + roundNo + " 轮不存在");
    }

    private void recordAudit(long operatorId, String action, int roundNo, String detail) {
        auditService.record(operatorId, action, "ROUND", String.valueOf(roundNo), detail);
    }

    private static String detail(int roundNo, RoundState roundState, CampaignState campaignState) {
        return "{\"roundNo\":" + roundNo
                + ",\"roundState\":\"" + roundState
                + "\",\"campaignState\":\"" + campaignState + "\"}";
    }

    private static void validateRoundNo(int roundNo) {
        if (roundNo < 1 || roundNo > 3) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "roundNo 必须为 1、2 或 3");
        }
    }
}

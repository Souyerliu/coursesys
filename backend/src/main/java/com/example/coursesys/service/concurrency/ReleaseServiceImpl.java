package com.example.coursesys.service.concurrency;

import com.example.coursesys.common.api.ErrorCode;
import com.example.coursesys.common.exception.BusinessException;
import com.example.coursesys.concurrency.PhaseGuard;
import com.example.coursesys.concurrency.SeatTable;
import com.example.coursesys.dto.response.ReleasePendingResponse;
import com.example.coursesys.entity.SeatReleaseBatch;
import com.example.coursesys.entity.SelectionCampaign;
import com.example.coursesys.entity.SelectionRound;
import com.example.coursesys.entity.TeachingClass;
import com.example.coursesys.enums.CampaignState;
import com.example.coursesys.enums.RoundState;
import com.example.coursesys.mapper.EnrollmentMapper;
import com.example.coursesys.mapper.SeatReleaseBatchMapper;
import com.example.coursesys.mapper.TeachingClassMapper;
import com.example.coursesys.service.audit.AdminAuditService;
import com.example.coursesys.service.selection.SelectionStateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 第三轮模拟 12:00 放号：清零待释放名额、记录批次并回补内存余量快照。
 */
@Service
@RequiredArgsConstructor
public class ReleaseServiceImpl implements ReleaseService {

    private final SelectionStateService stateService;
    private final TeachingClassMapper teachingClassMapper;
    private final EnrollmentMapper enrollmentMapper;
    private final SeatReleaseBatchMapper seatReleaseBatchMapper;
    private final SeatTable seatTable;
    private final SelectionSnapshotManager snapshotManager;
    private final AdminAuditService auditService;
    private final PhaseGuard phaseGuard;
    private final TransactionTemplate transactionTemplate;

    @Override
    public ReleasePendingResponse releasePending(long operatorId) {
        return phaseGuard.withWriteLock(() -> {
            ReleaseOutcome outcome = transactionTemplate.execute(status -> {
                SelectionCampaign campaign = stateService.requireCurrentCampaign();
                SelectionRound round = stateService.requireRound(campaign.getId(), 3);
                if (!CampaignState.RUNNING.name().equals(campaign.getState())
                        || campaign.getCurrentRound() == null
                        || campaign.getCurrentRound() != 3
                        || round.getState() != RoundState.GRABBING) {
                    throw new BusinessException(ErrorCode.ROUND_STATE_CONFLICT,
                            "只有第 3 轮 GRABBING 状态可以放号");
                }

                List<TeachingClass> pendingClasses = teachingClassMapper.selectWithPendingRelease();
                int releasedCount = pendingClasses.stream()
                        .mapToInt(item -> safeInt(item.getPendingReleaseCount()))
                        .sum();

                if (pendingClasses.isEmpty() || releasedCount == 0) {
                    auditService.record(operatorId, "RELEASE_PENDING", "ROUND", "3",
                            "{\"releasedCount\":0,\"classCount\":0}");
                    return new ReleaseOutcome(new ReleasePendingResponse(null, 0, 0, 0,
                            "已模拟 12:00 放号"), List.of());
                }

                SeatReleaseBatch batch = new SeatReleaseBatch();
                batch.setRoundId(round.getId());
                batch.setTriggeredBy(operatorId);
                batch.setTriggeredAt(LocalDateTime.now());
                batch.setTotalReleased(releasedCount);
                if (seatReleaseBatchMapper.insert(batch) != 1 || batch.getId() == null) {
                    throw new BusinessException(ErrorCode.INTERNAL_ERROR, "放号批次写入失败");
                }

                if (teachingClassMapper.clearAllPendingRelease() <= 0) {
                    throw new BusinessException(ErrorCode.INTERNAL_ERROR, "待释放名额清零失败");
                }
                if (enrollmentMapper.assignReleaseBatch(batch.getId()) <= 0) {
                    throw new BusinessException(ErrorCode.INTERNAL_ERROR, "退课记录批次关联失败");
                }

                String detail = "{\"batchId\":" + batch.getId()
                        + ",\"releasedCount\":" + releasedCount
                        + ",\"classCount\":" + pendingClasses.size() + "}";
                auditService.record(operatorId, "RELEASE_PENDING", "ROUND", "3", detail);
                return new ReleaseOutcome(new ReleasePendingResponse(batch.getId(),
                        releasedCount, pendingClasses.size(), 0, "已模拟 12:00 放号"),
                        pendingClasses);
            });

            if (outcome != null && !outcome.releasedClasses().isEmpty()) {
                if (seatTable.isInitialized()) {
                    for (TeachingClass teachingClass : outcome.releasedClasses()) {
                        seatTable.release(teachingClass.getId(),
                                safeInt(teachingClass.getPendingReleaseCount()));
                    }
                } else {
                    snapshotManager.initializeRound3Snapshots();
                }
            }
            return outcome == null ? null : outcome.response();
        });
    }

    private static int safeInt(Integer value) {
        return value == null ? 0 : value;
    }

    private record ReleaseOutcome(ReleasePendingResponse response,
                                  List<TeachingClass> releasedClasses) {
    }
}

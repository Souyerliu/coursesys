package com.example.coursesys.service.concurrency;

import com.example.coursesys.concurrency.PhaseGuard;
import com.example.coursesys.concurrency.SeatTable;
import com.example.coursesys.entity.SelectionCampaign;
import com.example.coursesys.entity.SelectionRound;
import com.example.coursesys.enums.CampaignState;
import com.example.coursesys.enums.RoundState;
import com.example.coursesys.service.selection.SelectionStateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 应用重启后，如果当前正处于第 3 轮 GRABBING，则按数据库重建内存快照。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SelectionSnapshotInitializer implements ApplicationRunner {

    private final SelectionStateService stateService;
    private final PhaseGuard phaseGuard;
    private final SeatTable seatTable;
    private final SelectionSnapshotManager snapshotManager;

    @Override
    public void run(ApplicationArguments args) {
        try {
            phaseGuard.withWriteLock(() -> {
                if (seatTable.isInitialized()) {
                    return;
                }
                SelectionCampaign campaign = stateService.requireCurrentCampaign();
                if (!CampaignState.RUNNING.name().equals(campaign.getState())
                        || campaign.getCurrentRound() == null
                        || campaign.getCurrentRound() != 3) {
                    return;
                }
                SelectionRound round = stateService.requireRound(campaign.getId(), 3);
                if (round.getState() == RoundState.GRABBING) {
                    snapshotManager.initializeRound3Snapshots();
                }
            });
        } catch (RuntimeException ex) {
            log.warn("启动时重建第 3 轮快照失败，将在首次抢课或放号时按需重建：{}", ex.getMessage());
        }
    }
}

package com.example.coursesys.service.selection;

import com.example.coursesys.concurrency.PhaseGuard;
import com.example.coursesys.dto.response.SelectionOverviewResponse;
import com.example.coursesys.entity.SelectionCampaign;
import com.example.coursesys.entity.SelectionRound;
import com.example.coursesys.entity.StudentRoundAccount;
import com.example.coursesys.enums.CampaignState;
import com.example.coursesys.enums.RoundState;
import com.example.coursesys.mapper.BidMapper;
import com.example.coursesys.mapper.EnrollmentMapper;
import com.example.coursesys.mapper.StudentRoundAccountMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/**
 * 学生选课页所需的当前活动、轮次与意愿值总览。
 */
@Service
@RequiredArgsConstructor
public class SelectionQueryServiceImpl implements SelectionQueryService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final SelectionStateService stateService;
    private final PhaseGuard phaseGuard;
    private final StudentRoundAccountMapper accountMapper;
    private final BidMapper bidMapper;
    private final EnrollmentMapper enrollmentMapper;

    @Override
    public SelectionOverviewResponse select(long studentId) {
        return phaseGuard.withReadLock(() -> {
            SelectionCampaign campaign = stateService.requireCurrentCampaign();
            int currentRoundNo = campaign.getCurrentRound() == null || campaign.getCurrentRound() == 0
                    ? 1 : campaign.getCurrentRound();
            SelectionRound round = stateService.requireRound(campaign.getId(), currentRoundNo);

            SelectionOverviewResponse.PointsInfo points = null;
            long activeBidCount = 0;
            if (currentRoundNo <= 2) {
                activeBidCount = bidMapper.countActiveByRoundAndStudent(round.getId(), studentId);
                StudentRoundAccount account =
                        accountMapper.selectByRoundAndStudent(round.getId(), studentId);
                if (account != null) {
                    int total = safeInt(account.getTotalPoints());
                    int used = safeInt(account.getUsedPoints());
                    points = new SelectionOverviewResponse.PointsInfo(total, used, total - used);
                } else if (round.getState() == RoundState.NOT_STARTED) {
                    int total = campaign.getWishPoints() == null ? 100 : campaign.getWishPoints();
                    points = new SelectionOverviewResponse.PointsInfo(total, 0, total);
                }
            }

            long confirmedCourseCount = enrollmentMapper.countVisibleConfirmed(studentId);
            return new SelectionOverviewResponse(
                    new SelectionOverviewResponse.CampaignInfo(campaign.getId(), campaign.getName(),
                            campaign.getTerm(), CampaignState.valueOf(campaign.getState())),
                    new SelectionOverviewResponse.RoundInfo(round.getRoundNo(), round.getState(),
                            toOffset(round.getOpenedAt()), toOffset(round.getClosedAt()),
                            toOffset(round.getDrawnAt()), toOffset(round.getPublishedAt())),
                    points,
                    activeBidCount,
                    confirmedCourseCount,
                    OffsetDateTime.now(ZONE));
        });
    }

    private static OffsetDateTime toOffset(LocalDateTime time) {
        return time == null ? null : time.atZone(ZONE).toOffsetDateTime();
    }

    private static int safeInt(Integer value) {
        return value == null ? 0 : value;
    }
}

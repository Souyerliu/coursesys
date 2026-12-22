package com.example.coursesys.service.selection;

import com.example.coursesys.common.api.ErrorCode;
import com.example.coursesys.common.exception.BusinessException;
import com.example.coursesys.entity.SelectionCampaign;
import com.example.coursesys.entity.SelectionRound;
import com.example.coursesys.mapper.SelectionCampaignMapper;
import com.example.coursesys.mapper.SelectionRoundMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 选课活动与轮次的只读查询封装，统一处理“活动/轮次不存在”的错误。
 */
@Service
@RequiredArgsConstructor
public class SelectionStateService {

    private final SelectionCampaignMapper campaignMapper;
    private final SelectionRoundMapper roundMapper;

    public SelectionCampaign requireCurrentCampaign() {
        SelectionCampaign campaign = campaignMapper.selectCurrent();
        if (campaign == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "选课活动不存在");
        }
        return campaign;
    }

    public List<SelectionRound> requireRounds(SelectionCampaign campaign) {
        return roundMapper.selectByCampaignId(campaign.getId());
    }

    public SelectionRound requireRound(Long campaignId, int roundNo) {
        SelectionRound round = roundMapper.selectByCampaignAndRoundNo(campaignId, roundNo);
        if (round == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "第 " + roundNo + " 轮不存在");
        }
        return round;
    }

    public SelectionRound requireRoundById(Long roundId) {
        SelectionRound round = roundMapper.selectById(roundId);
        if (round == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "轮次不存在");
        }
        return round;
    }
}

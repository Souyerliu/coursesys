package com.example.coursesys.service.selection;

import com.example.coursesys.enums.CampaignState;
import com.example.coursesys.enums.RoundAction;
import com.example.coursesys.enums.RoundState;
import lombok.Getter;

/**
 * 教务动作前置状态不满足时由 {@link RoundStateMachine} 抛出。
 *
 * <p>RoundService 的实现负责将其转换为统一的 {@code BusinessException}，
 * 业务码 {@code ROUND_STATE_CONFLICT}、HTTP 409（设计文档 8.5），
 * 且不产生任何数据变更。</p>
 */
@Getter
public class IllegalRoundTransitionException extends RuntimeException {

    private final int roundNo;
    private final RoundAction action;
    private final CampaignState currentCampaignState;
    private final RoundState currentRoundState;

    public IllegalRoundTransitionException(int roundNo,
                                           RoundAction action,
                                           CampaignState currentCampaignState,
                                           RoundState currentRoundState,
                                           String requirement) {
        super("非法的轮次动作：第 " + roundNo + " 轮当前状态为 " + currentRoundState
                + "（活动状态 " + currentCampaignState + "），不能执行 " + action
                + "；前置条件：" + requirement);
        this.roundNo = roundNo;
        this.action = action;
        this.currentCampaignState = currentCampaignState;
        this.currentRoundState = currentRoundState;
    }

}

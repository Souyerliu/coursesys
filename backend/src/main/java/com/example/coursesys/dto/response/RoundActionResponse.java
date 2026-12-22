package com.example.coursesys.dto.response;

import com.example.coursesys.enums.CampaignState;
import com.example.coursesys.enums.RoundState;

/**
 * 教务状态动作接口（开始/结束/发布）的共同响应 data（设计文档 8.4）。
 *
 * @param roundNo        轮次号
 * @param state          动作完成后的轮次状态
 * @param campaignState  动作完成后的活动状态
 */
public record RoundActionResponse(int roundNo, RoundState state, CampaignState campaignState) {
}

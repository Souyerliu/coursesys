package com.example.coursesys.enums;

/**
 * 选课活动状态，对应 {@code selection_campaign.state}（设计文档 2.8.1）。
 */
public enum CampaignState {
    /** 活动草稿：仅允许导入课程数据，第 1 轮尚未开始。 */
    DRAFT,
    /** 选课进行中：三个轮次的推进都在该状态下完成。 */
    RUNNING,
    /** 全部轮次已结束（第 3 轮 CLOSED）。 */
    FINISHED
}

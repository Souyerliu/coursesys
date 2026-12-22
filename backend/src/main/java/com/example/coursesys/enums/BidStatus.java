package com.example.coursesys.enums;

/**
 * 志愿状态，对应 {@code bid.status}（设计文档 5.3.4）。
 */
public enum BidStatus {
    /** 有效志愿：尚未撤回、尚未结算。只有该状态参与抽签并占用本轮意愿值。 */
    ACTIVE,
    /** 抽签中签。 */
    WON,
    /** 抽签落选，结算时返还本轮意愿值。 */
    LOST,
    /** 学生已撤回，撤回时立即返还本轮意愿值。 */
    WITHDRAWN
}

package com.example.coursesys.enums;

/**
 * 轮次状态，对应 {@code selection_round.state}（设计文档 2.8.1、2.8.3）。
 *
 * <p>第 1/2 轮：{@link #NOT_STARTED} → {@link #BIDDING} → {@link #CLOSED}
 * → {@link #DRAWN} → {@link #PUBLISHED}；第 3 轮：{@link #NOT_STARTED}
 * → {@link #GRABBING} → {@link #CLOSED}。</p>
 */
public enum RoundState {
    /** 轮次尚未开始。 */
    NOT_STARTED,
    /** 第 1/2 轮填报中：学生可提交、修改、撤回志愿。 */
    BIDDING,
    /** 填报已结束：志愿与意愿值冻结，等待抽签（第 3 轮为结束抢课）。 */
    CLOSED,
    /** 第 1/2 轮已抽签但尚未发布：结果已写入数据库，学生端不可见。 */
    DRAWN,
    /** 第 1/2 轮结果已发布：学生端可见中签/落选结果。 */
    PUBLISHED,
    /** 第 3 轮抢课中：学生实时抢剩余名额、退课。 */
    GRABBING
}

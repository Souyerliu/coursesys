package com.example.coursesys.enums;

/**
 * 教务端可触发的轮次动作，对应设计文档 2.8.2 的“手动动作”表。
 *
 * <p>动作由 {@code /api/admin/rounds/{roundNo}/...} 接口触发，没有定时任务。
 * {@link #RELEASE_PENDING}（模拟 12:00 放号）不改变轮次状态，仅在第 3 轮
 * {@link RoundState#GRABBING} 状态下允许执行。</p>
 */
public enum RoundAction {
    /** 开始指定轮次（第 1 轮为活动 DRAFT → RUNNING；第 2/3 轮需上一轮已 PUBLISHED）。 */
    START,
    /** 结束当前轮次（第 3 轮结束同时将活动置为 FINISHED）。 */
    CLOSE,
    /** 对第 1/2 轮执行加权抽签，CLOSED → DRAWN。 */
    DRAW,
    /** 发布第 1/2 轮结果，DRAWN → PUBLISHED。 */
    PUBLISH,
    /** 模拟 12:00 放号，可重复执行，不改变状态（第 3 轮 GRABBING）。 */
    RELEASE_PENDING
}

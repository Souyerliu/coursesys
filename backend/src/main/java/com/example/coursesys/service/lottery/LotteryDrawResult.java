package com.example.coursesys.service.lottery;

/**
 * 一次抽签结算的数量摘要，用于构建 {@code DrawResponse} 与审计摘要。
 *
 * @param bidCount    参与结算的有效志愿数
 * @param winnerCount 中签志愿数
 * @param loserCount  落选志愿数
 */
public record LotteryDrawResult(long bidCount, long winnerCount, long loserCount) {
}

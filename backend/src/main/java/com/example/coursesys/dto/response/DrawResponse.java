package com.example.coursesys.dto.response;

import com.example.coursesys.enums.RoundState;

/**
 * {@code POST /api/admin/rounds/{roundNo}/draw} 成功响应 data（设计文档 8.4）。
 *
 * @param roundNo     轮次号
 * @param state       抽签完成后的轮次状态（DRAWN）
 * @param bidCount    参与结算的有效志愿数
 * @param winnerCount 中签志愿数
 * @param loserCount  落选志愿数
 */
public record DrawResponse(int roundNo,
                           RoundState state,
                           long bidCount,
                           long winnerCount,
                           long loserCount) {
}

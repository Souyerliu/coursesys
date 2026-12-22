package com.example.coursesys.dto.response;

import com.example.coursesys.enums.BidStatus;

/**
 * 撤回志愿成功响应 data（设计文档 8.3）。
 *
 * @param bidId           志愿 ID
 * @param status          撤回后的志愿状态（WITHDRAWN）
 * @param remainingPoints 返还后的本轮剩余意愿值
 */
public record BidWithdrawResponse(long bidId, BidStatus status, int remainingPoints) {
}

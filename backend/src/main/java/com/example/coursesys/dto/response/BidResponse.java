package com.example.coursesys.dto.response;

import com.example.coursesys.enums.BidStatus;

/**
 * 提交/修改志愿成功响应 data（设计文档 8.3）。
 *
 * @param bidId           志愿 ID
 * @param roundNo         轮次号
 * @param classId         教学班 ID
 * @param courseCode      课程号
 * @param points          当前志愿点数
 * @param remainingPoints 本轮剩余意愿值
 * @param status          志愿状态（新提交与修改均为 ACTIVE）
 */
public record BidResponse(long bidId,
                          int roundNo,
                          long classId,
                          String courseCode,
                          int points,
                          int remainingPoints,
                          BidStatus status) {
}

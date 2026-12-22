package com.example.coursesys.dto.response;

import com.example.coursesys.enums.BidStatus;

/**
 * 学生查看志愿/结果列表的条目（{@code GET /api/student/bids}、
 * {@code GET /api/student/results}，设计文档 8.3）。
 *
 * <p>抽签前 {@code weightSnapshot} 与 {@code resultRank} 为 {@code null}；
 * 抽签后写入，其中中签 {@code status=WON}、落选 {@code status=LOST}。
 * 处于 DRAWN 且尚未发布的轮次不返回这些数据，接口返回 409
 * {@code RESULT_NOT_PUBLISHED}。</p>
 *
 * @param bidId          志愿 ID
 * @param roundNo        轮次号
 * @param classId        教学班 ID
 * @param courseCode     课程号
 * @param courseName     课程名
 * @param jxbmc          教学班名称
 * @param points         志愿点数
 * @param weightSnapshot 抽签权重快照（当前等于 points）
 * @param status         志愿状态
 * @param resultRank     抽签排序名次
 */
public record BidView(long bidId,
                      int roundNo,
                      long classId,
                      String courseCode,
                      String courseName,
                      String jxbmc,
                      int points,
                      Integer weightSnapshot,
                      BidStatus status,
                      Integer resultRank) {
}

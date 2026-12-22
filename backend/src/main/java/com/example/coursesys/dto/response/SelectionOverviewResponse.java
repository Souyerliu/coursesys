package com.example.coursesys.dto.response;

import com.example.coursesys.enums.CampaignState;
import com.example.coursesys.enums.RoundState;

import java.time.OffsetDateTime;

/**
 * {@code GET /api/student/selection} 的响应 data（设计文档 8.3）。
 *
 * @param campaign             当前选课活动
 * @param round                当前轮次
 * @param points               当前轮次意愿值；第 3 轮为 {@code null}
 * @param activeBidCount       当前学生本轮有效志愿数
 * @param confirmedCourseCount 当前学生对已发布结果可见的已确认课程数
 * @param serverTime           服务端当前时间
 */
public record SelectionOverviewResponse(
        CampaignInfo campaign,
        RoundInfo round,
        PointsInfo points,
        long activeBidCount,
        long confirmedCourseCount,
        OffsetDateTime serverTime) {

    /**
     * @param id    活动 ID
     * @param name  活动名称
     * @param term  学期编码
     * @param state 活动状态
     */
    public record CampaignInfo(Long id, String name, String term, CampaignState state) {
    }

    /**
     * @param roundNo     轮次号（1、2、3）
     * @param state       轮次状态
     * @param openedAt    开始时间，未开始为 {@code null}
     * @param closedAt    结束时间，未结束为 {@code null}
     * @param drawnAt     抽签时间，第 3 轮或未抽签为 {@code null}
     * @param publishedAt 发布时间，第 3 轮或未发布为 {@code null}
     */
    public record RoundInfo(int roundNo,
                            RoundState state,
                            OffsetDateTime openedAt,
                            OffsetDateTime closedAt,
                            OffsetDateTime drawnAt,
                            OffsetDateTime publishedAt) {
    }

    /**
     * @param total     本轮总点数
     * @param used      本轮已占用点数
     * @param remaining 本轮剩余点数
     */
    public record PointsInfo(int total, int used, int remaining) {
    }
}

package com.example.coursesys.dto.request;

/**
 * {@code POST /api/student/bids} 请求体（设计文档 8.3）。
 *
 * <p>字段使用包装类型，便于服务层区分“缺失字段”，并统一转换为
 * {@code VALIDATION_ERROR}(400)；{@code points} 还须满足 1–100 且本轮剩余意愿值足够。</p>
 *
 * @param roundNo 轮次号，必须是第 1/2 轮当前轮次
 * @param classId 教学班 ID
 * @param points  本次投入的意愿值
 */
public record SubmitBidRequest(Integer roundNo, Long classId, Integer points) {
}

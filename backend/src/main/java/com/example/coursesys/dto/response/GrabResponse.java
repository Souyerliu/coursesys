package com.example.coursesys.dto.response;

/**
 * 第三轮抢课 {@code POST /api/student/classes/{classId}/grab} 的响应 data（设计文档 8.3）。
 *
 * @param classId         教学班 ID
 * @param enrollmentId    选课记录 ID；已在该教学班有效时返回原有记录 ID
 * @param result          结果：{@code SUCCESS} 或 {@code ALREADY_ENROLLED}
 * @param alreadyEnrolled 是否之前已经有效选课
 * @param availableCount  操作后的公开余量
 */
public record GrabResponse(long classId,
                           long enrollmentId,
                           String result,
                           boolean alreadyEnrolled,
                           int availableCount) {
}

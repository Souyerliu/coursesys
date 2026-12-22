package com.example.coursesys.dto.response;

/**
 * 学生退课 {@code DELETE /api/student/enrollments/{enrollmentId}} 的响应 data（设计文档 8.3）。
 *
 * @param enrollmentId        选课记录 ID
 * @param result              结果：{@code IMMEDIATE} 或 {@code PENDING_RELEASE}
 * @param availableCount      操作后的公开余量
 * @param pendingReleaseCount 操作后的待释放名额数
 * @param message             给前端展示的提示
 */
public record EnrollmentWithdrawResponse(long enrollmentId,
                                         String result,
                                         int availableCount,
                                         int pendingReleaseCount,
                                         String message) {
}

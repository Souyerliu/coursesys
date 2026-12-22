package com.example.coursesys.dto.response;

/**
 * 教务模拟 12:00 放号 {@code POST /api/admin/rounds/3/release-pending} 的响应 data
 * （设计文档 8.4）。
 *
 * @param batchId         放号批次 ID；没有待释放名额时不生成批次，返回 {@code null}
 * @param releasedCount   本次释放名额总数
 * @param classCount      涉及的教学班数
 * @param pendingRemaining 放号后剩余待释放名额数
 * @param message         给前端展示的提示
 */
public record ReleasePendingResponse(Long batchId,
                                     int releasedCount,
                                     int classCount,
                                     int pendingRemaining,
                                     String message) {
}

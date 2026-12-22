package com.example.coursesys.dto.request;

/**
 * {@code PUT /api/student/bids/{bidId}} 请求体（设计文档 8.3）。
 *
 * @param points 新的志愿点数；按与原点数的差额扣减/返还本轮意愿值
 */
public record UpdateBidRequest(Integer points) {
}

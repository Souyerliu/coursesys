package com.example.coursesys.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 第三轮模拟 12:00 放号批次，对应 {@code seat_release_batch} 表。
 */
@Data
public class SeatReleaseBatch {
    private Long id;
    private Long roundId;
    private Long triggeredBy;
    private LocalDateTime triggeredAt;
    private Integer totalReleased;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

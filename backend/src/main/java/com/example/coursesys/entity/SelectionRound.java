package com.example.coursesys.entity;

import com.example.coursesys.enums.RoundState;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 选课轮次，对应 {@code selection_round} 表。
 */
@Data
public class SelectionRound {
    private Long id;
    private Long campaignId;
    private Integer roundNo;
    private RoundState state;
    private LocalDateTime openedAt;
    private LocalDateTime closedAt;
    private LocalDateTime drawnAt;
    private LocalDateTime publishedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

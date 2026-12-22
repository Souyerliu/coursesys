package com.example.coursesys.entity;

import com.example.coursesys.enums.CampaignState;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 选课活动，对应 {@code selection_campaign} 表。
 */
@Data
public class SelectionCampaign {
    private Long id;
    private String name;
    private String term;
    private CampaignState state;
    private Integer currentRound;
    private Integer wishPoints;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

package com.example.coursesys.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SelectionCampaign {
    private Long id;
    private String name;
    private String term;
    private String state;
    private Integer currentRound;
    private Integer wishPoints;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

package com.example.coursesys.dto.response;

import lombok.Data;

@Data
public class RoundStatsResponse {
    private Integer roundNo;
    private String state;
    private Long bidCount;
    private Long bidStudentCount;
    private Long winnerCount;
    private Long loserCount;
    private Long withdrawnBidCount;
    private Double averagePoints;
}
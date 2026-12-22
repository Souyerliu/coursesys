package com.example.coursesys.dto.response;

import com.example.coursesys.enums.CampaignState;
import com.example.coursesys.enums.RoundState;
import lombok.Data;

import java.util.List;

@Data
public class DashboardResponse {

    private CampaignInfo campaign;
    private List<RoundInfo> rounds;
    private Long pendingReleaseTotal;
    private Summary summary;

    @Data
    public static class CampaignInfo {
        private Long id;
        private String name;
        private String term;
        private CampaignState state;
        private Integer currentRound;
    }

    @Data
    public static class RoundInfo {
        private Integer roundNo;
        private RoundState state;
    }

    @Data
    public static class Summary {
        private Long studentCount;
        private Long courseCount;
        private Long classCount;
        private Long meetingCount;
        private Long totalCapacity;
        private Long enrolledCount;
        private Long pendingReleaseCount;
    }
}
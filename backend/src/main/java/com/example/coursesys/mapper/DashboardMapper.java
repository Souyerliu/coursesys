package com.example.coursesys.mapper;

import com.example.coursesys.dto.response.DashboardResponse;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DashboardMapper {

    DashboardResponse.CampaignInfo selectCampaign();

    java.util.List<DashboardResponse.RoundInfo> selectRounds(Long campaignId);

    DashboardResponse.Summary selectSummary();

    Long selectPendingReleaseTotal();
}
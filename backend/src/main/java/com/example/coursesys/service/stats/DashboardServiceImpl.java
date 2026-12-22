package com.example.coursesys.service.stats;

import com.example.coursesys.dto.response.DashboardResponse;
import com.example.coursesys.mapper.DashboardMapper;
import org.springframework.stereotype.Service;

@Service
public class DashboardServiceImpl implements DashboardService {

    private final DashboardMapper dashboardMapper;

    public DashboardServiceImpl(DashboardMapper dashboardMapper) {
        this.dashboardMapper = dashboardMapper;
    }

    @Override
    public DashboardResponse getDashboard() {
        DashboardResponse resp = new DashboardResponse();
        DashboardResponse.CampaignInfo campaign = dashboardMapper.selectCampaign();
        resp.setCampaign(campaign);
        if (campaign != null && campaign.getId() != null) {
            resp.setRounds(dashboardMapper.selectRounds(campaign.getId()));
        } else {
            resp.setRounds(java.util.Collections.emptyList());
        }
        resp.setPendingReleaseTotal(dashboardMapper.selectPendingReleaseTotal());
        resp.setSummary(dashboardMapper.selectSummary());
        return resp;
    }
}
package com.example.coursesys.mapper;

import com.example.coursesys.entity.SelectionCampaign;
import com.example.coursesys.enums.CampaignState;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SelectionCampaignMapper {

    SelectionCampaign selectCurrent();

    int updateStateAndCurrentRound(@Param("id") Long id,
                                   @Param("state") CampaignState state,
                                   @Param("currentRound") Integer currentRound);
}

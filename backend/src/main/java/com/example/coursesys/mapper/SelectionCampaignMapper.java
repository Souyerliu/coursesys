package com.example.coursesys.mapper;

import com.example.coursesys.entity.SelectionCampaign;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SelectionCampaignMapper {

    SelectionCampaign selectCurrent();
}

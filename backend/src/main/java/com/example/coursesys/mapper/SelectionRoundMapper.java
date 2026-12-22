package com.example.coursesys.mapper;

import com.example.coursesys.entity.SelectionRound;
import com.example.coursesys.enums.RoundState;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface SelectionRoundMapper {

    List<SelectionRound> selectByCampaignId(@Param("campaignId") Long campaignId);

    SelectionRound selectByCampaignAndRoundNo(@Param("campaignId") Long campaignId,
                                              @Param("roundNo") int roundNo);

    SelectionRound selectById(@Param("id") Long id);

    int updateStateAndOpenedAt(@Param("id") Long id,
                               @Param("state") RoundState state,
                               @Param("openedAt") LocalDateTime openedAt);

    int updateStateAndClosedAt(@Param("id") Long id,
                               @Param("state") RoundState state,
                               @Param("closedAt") LocalDateTime closedAt);

    int updateStateAndDrawnAt(@Param("id") Long id,
                              @Param("state") RoundState state,
                              @Param("drawnAt") LocalDateTime drawnAt);

    int updateStateAndPublishedAt(@Param("id") Long id,
                                  @Param("state") RoundState state,
                                  @Param("publishedAt") LocalDateTime publishedAt);
}

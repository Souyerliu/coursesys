package com.example.coursesys.mapper;

import com.example.coursesys.dto.response.BidView;
import com.example.coursesys.entity.Bid;
import com.example.coursesys.enums.BidStatus;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface BidMapper {

    int insert(Bid bid);

    Bid selectById(@Param("id") Long id);

    List<Long> selectActiveClassIdsByRound(@Param("roundId") Long roundId);

    List<Bid> selectActiveByRoundAndClass(@Param("roundId") Long roundId,
                                          @Param("classId") Long classId);

    int countActiveByRoundAndStudentAndCourse(@Param("roundId") Long roundId,
                                              @Param("studentId") Long studentId,
                                              @Param("courseCode") String courseCode);

    int countActiveByRoundAndStudent(@Param("roundId") Long roundId,
                                     @Param("studentId") Long studentId);

    int updatePoints(@Param("id") Long id, @Param("points") int points);

    int updateResult(@Param("id") Long id,
                     @Param("weightSnapshot") Integer weightSnapshot,
                     @Param("resultRank") Integer resultRank,
                     @Param("status") BidStatus status);

    int updateWithdrawn(@Param("id") Long id, @Param("withdrawnAt") LocalDateTime withdrawnAt);

    List<BidView> selectViewsByRoundAndStudent(@Param("roundId") Long roundId,
                                               @Param("studentId") Long studentId);
}

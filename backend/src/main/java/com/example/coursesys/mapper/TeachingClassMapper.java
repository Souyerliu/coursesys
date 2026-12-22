package com.example.coursesys.mapper;

import com.example.coursesys.dto.response.TeachingClassSummaryResponse;
import com.example.coursesys.entity.TeachingClass;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TeachingClassMapper {

    int upsertBatch(@Param("list") List<TeachingClass> list);

    List<TeachingClass> selectAllIdAndJxbmc();

    long countClasses(
            @Param("keyword") String keyword,
            @Param("college") String college,
            @Param("courseType") String courseType,
            @Param("hasSeat") Boolean hasSeat,
            @Param("isFull") Boolean isFull
    );

    List<TeachingClassSummaryResponse> selectClassPage(
            @Param("keyword") String keyword,
            @Param("college") String college,
            @Param("courseType") String courseType,
            @Param("hasSeat") Boolean hasSeat,
            @Param("isFull") Boolean isFull,
            @Param("offset") int offset,
            @Param("size") int size
    );

    TeachingClassSummaryResponse selectClassSummaryById(@Param("classId") Long classId);

    TeachingClass selectById(@Param("id") Long id);

    List<TeachingClass> selectAll();

    List<TeachingClass> selectWithPendingRelease();

    int incrementEnrolledCount(@Param("classId") Long classId);

    int incrementEnrolledCountBy(@Param("classId") Long classId, @Param("count") int count);

    int decrementEnrolledCount(@Param("classId") Long classId);

    int moveEnrolledToPending(@Param("classId") Long classId);

    int clearAllPendingRelease();
}

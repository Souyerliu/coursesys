package com.example.coursesys.mapper;

import com.example.coursesys.entity.TeachingClass;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface TeachingClassMapper {

    TeachingClass selectById(@Param("id") Long id);

    List<TeachingClass> selectAll();

    List<TeachingClass> selectWithPendingRelease();

    int incrementEnrolledCount(@Param("classId") Long classId);

    int incrementEnrolledCountBy(@Param("classId") Long classId, @Param("count") int count);

    int decrementEnrolledCount(@Param("classId") Long classId);

    int moveEnrolledToPending(@Param("classId") Long classId);

    int clearAllPendingRelease();
}

package com.example.coursesys.mapper;

import com.example.coursesys.entity.StudentRoundAccount;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface StudentRoundAccountMapper {

    StudentRoundAccount selectByRoundAndStudent(@Param("roundId") Long roundId,
                                                @Param("studentId") Long studentId);

    int insertForAllStudents(@Param("roundId") Long roundId,
                             @Param("totalPoints") int totalPoints);

    int adjustUsedPoints(@Param("roundId") Long roundId,
                         @Param("studentId") Long studentId,
                         @Param("delta") int delta);
}

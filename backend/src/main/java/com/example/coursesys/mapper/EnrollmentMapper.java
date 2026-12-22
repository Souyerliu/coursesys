package com.example.coursesys.mapper;

import com.example.coursesys.entity.Enrollment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface EnrollmentMapper {

    int insert(Enrollment enrollment);

    Enrollment selectById(@Param("id") Long id);

    Enrollment selectActiveByStudentAndClass(@Param("studentId") Long studentId,
                                             @Param("classId") Long classId);

    Enrollment selectActiveByStudentAndCourse(@Param("studentId") Long studentId,
                                              @Param("courseCode") String courseCode);

    List<Enrollment> selectByStudent(@Param("studentId") Long studentId);

    List<Enrollment> selectAllActive();

    long countVisibleConfirmed(@Param("studentId") Long studentId);

    int updateWithdrawnImmediate(@Param("id") Long id,
                                 @Param("withdrawnAt") LocalDateTime withdrawnAt);

    int updateWithdrawnPending(@Param("id") Long id,
                               @Param("withdrawnAt") LocalDateTime withdrawnAt);

    int assignReleaseBatch(@Param("batchId") Long batchId);
}

package com.example.coursesys.mapper;

import com.example.coursesys.entity.ClassMeeting;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ClassMeetingMapper {

    int upsertBatch(@Param("list") List<ClassMeeting> list);

    List<ClassMeeting> selectByClassId(@Param("classId") Long classId);

    List<ClassMeeting> selectByStudentActiveEnrollments(@Param("studentId") Long studentId);

    List<ClassMeeting> selectByStudentActiveBids(@Param("roundId") Long roundId,
                                                 @Param("studentId") Long studentId);

    List<ClassMeeting> selectAll();
}

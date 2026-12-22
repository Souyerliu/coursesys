package com.example.coursesys.mapper;

import com.example.coursesys.entity.StudentProfile;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface StudentProfileMapper {

    StudentProfile selectByUserId(@Param("userId") Long userId);

    StudentProfile selectByStudentNo(@Param("studentNo") String studentNo);
}

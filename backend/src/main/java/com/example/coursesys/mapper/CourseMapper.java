package com.example.coursesys.mapper;

import com.example.coursesys.entity.Course;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CourseMapper {

    long countAll();

    Course selectByKch(@Param("kch") String kch);
}

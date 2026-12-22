package com.example.coursesys.mapper;

import com.example.coursesys.entity.Course;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CourseMapper {

    int upsertBatch(@Param("list") List<Course> list);

    long countAll();

    Course selectByKch(@Param("kch") String kch);
}

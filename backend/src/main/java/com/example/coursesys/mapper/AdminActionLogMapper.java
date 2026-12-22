package com.example.coursesys.mapper;

import com.example.coursesys.entity.AdminActionLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AdminActionLogMapper {

    int insert(AdminActionLog log);

    long countAll();

    List<AdminActionLog> selectPage(@Param("offset") int offset, @Param("size") int size);
}

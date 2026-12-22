package com.example.coursesys.mapper;

import com.example.coursesys.entity.SeatReleaseBatch;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SeatReleaseBatchMapper {

    int insert(SeatReleaseBatch batch);
}

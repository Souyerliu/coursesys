package com.example.coursesys.mapper;

import com.example.coursesys.entity.AdminActionLog;
import lombok.Data;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface AdminActionLogMapper {

    int insert(AdminActionLog log);

    long countAll();

    List<AdminActionLog> selectPage(@Param("offset") int offset, @Param("size") int size);

    List<AdminLogWithActor> selectPageWithActor(@Param("offset") int offset, @Param("size") int size);

    @Data
    class AdminLogWithActor {
        private Long id;
        private Long actorId;
        private String actorName;
        private String action;
        private String targetType;
        private String targetId;
        private String detailJson;
        private LocalDateTime createdAt;
    }
}

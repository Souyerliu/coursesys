package com.example.coursesys.service.audit;

import com.example.coursesys.entity.AdminActionLog;
import com.example.coursesys.mapper.AdminActionLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 教务审计日志基础写入服务（供课程导入、轮次推进、抽签、放号等教务动作调用）。
 */
@Service
@RequiredArgsConstructor
public class AdminAuditService {

    private final AdminActionLogMapper adminActionLogMapper;

    public void record(Long actorId, String action, String targetType, String targetId, String detailJson) {
        AdminActionLog log = new AdminActionLog();
        log.setActorId(actorId);
        log.setAction(action);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setDetailJson(detailJson);
        adminActionLogMapper.insert(log);
    }
}

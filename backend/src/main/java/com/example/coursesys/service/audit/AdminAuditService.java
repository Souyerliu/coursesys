package com.example.coursesys.service.audit;

import com.example.coursesys.common.api.PageResult;
import com.example.coursesys.dto.response.AdminLogResponse;
import com.example.coursesys.entity.AdminActionLog;
import com.example.coursesys.mapper.AdminActionLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.Collections;
import java.util.List;

/**
 * 教务审计日志服务：提供写入（供各教务动作调用）与分页查询。
 */
@Service
@RequiredArgsConstructor
public class AdminAuditService {

    private static final int DEFAULT_PAGE = 1;
    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;
    private static final ObjectMapper JSON = JsonMapper.builder().build();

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

    public PageResult<AdminLogResponse> queryLogs(Integer page, Integer size) {
        int safePage = (page == null || page < 1) ? DEFAULT_PAGE : page;
        int safeSize = (size == null || size < 1) ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);
        int offset = (safePage - 1) * safeSize;

        long total = adminActionLogMapper.countAll();
        if (total == 0) {
            return PageResult.of(Collections.emptyList(), 0, safePage, safeSize);
        }

        List<AdminActionLogMapper.AdminLogWithActor> rows =
                adminActionLogMapper.selectPageWithActor(offset, safeSize);
        List<AdminLogResponse> records = rows.stream()
                .map(row -> AdminLogResponse.builder()
                        .id(row.getId())
                        .actorName(row.getActorName())
                        .action(row.getAction())
                        .targetType(row.getTargetType())
                        .targetId(row.getTargetId())
                        .detail(parseDetailJson(row.getDetailJson()))
                        .createdAt(row.getCreatedAt())
                        .build())
                .toList();

        return PageResult.of(records, total, safePage, safeSize);
    }

    private static Object parseDetailJson(String detailJson) {
        if (detailJson == null || detailJson.isBlank()) {
            return null;
        }
        try {
            return JSON.readValue(detailJson, Object.class);
        } catch (Exception ex) {
            return detailJson;
        }
    }
}

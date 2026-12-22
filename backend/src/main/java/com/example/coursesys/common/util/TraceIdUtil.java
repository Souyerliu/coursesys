package com.example.coursesys.common.util;

import org.slf4j.MDC;

import java.util.UUID;

/**
 * 请求链路追踪 ID 工具（基于 SLF4J MDC）。
 */
public final class TraceIdUtil {

    public static final String MDC_KEY = "traceId";
    public static final String HEADER_NAME = "X-Trace-Id";

    private TraceIdUtil() {
    }

    public static String generate() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    public static String currentOrCreate() {
        String existing = MDC.get(MDC_KEY);
        if (existing != null && !existing.isBlank()) {
            return existing;
        }
        String created = generate();
        MDC.put(MDC_KEY, created);
        return created;
    }

    public static void set(String traceId) {
        MDC.put(MDC_KEY, traceId);
    }

    public static void clear() {
        MDC.remove(MDC_KEY);
    }
}

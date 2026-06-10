package com.xm.rag.observability;

import java.util.UUID;
import org.slf4j.MDC;

/**
 * TraceId 上下文持有器。
 */
public final class TraceIdHolder {

    /**
     * MDC 中的 traceId 键名。
     */
    public static final String TRACE_ID_KEY = "traceId";

    /**
     * 工具类禁止实例化。
     */
    private TraceIdHolder() {
    }

    /**
     * 获取当前 traceId，不存在时自动生成并写入 MDC。
     *
     * @return 当前 traceId
     */
    public static String getOrCreateTraceId() {
        String traceId = MDC.get(TRACE_ID_KEY);
        if (traceId == null || traceId.isBlank()) {
            traceId = UUID.randomUUID().toString();
            MDC.put(TRACE_ID_KEY, traceId);
        }
        return traceId;
    }

    /**
     * 写入指定 traceId。
     *
     * @param traceId 指定 traceId
     */
    public static void setTraceId(String traceId) {
        if (traceId == null || traceId.isBlank()) {
            getOrCreateTraceId();
            return;
        }
        MDC.put(TRACE_ID_KEY, traceId);
    }

    /**
     * 清理当前线程的 traceId。
     */
    public static void clear() {
        MDC.remove(TRACE_ID_KEY);
    }
}

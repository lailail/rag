package com.xm.rag.evaluation.application;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 单次压测请求结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoadTestSampleResult {

    /**
     * 并发档位。
     */
    private int concurrencyLevel;

    /**
     * 请求序号。
     */
    private int requestIndex;

    /**
     * 请求是否成功。
     */
    private boolean success;

    /**
     * HTTP 状态码。
     */
    private int statusCode;

    /**
     * 请求耗时，单位毫秒。
     */
    private long latencyMs;

    /**
     * 追踪标识。
     */
    private String traceId;
}

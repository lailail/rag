package com.xm.rag.evaluation.application;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 单个并发档位的压测汇总。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoadTestLevelSummary {

    /**
     * 并发档位。
     */
    private int concurrencyLevel;

    /**
     * 请求总数。
     */
    private int requestCount;

    /**
     * 成功率。
     */
    private double successRate;

    /**
     * P50 延迟。
     */
    private long p50LatencyMs;

    /**
     * P90 延迟。
     */
    private long p90LatencyMs;

    /**
     * P95 延迟。
     */
    private long p95LatencyMs;

    /**
     * P99 延迟。
     */
    private long p99LatencyMs;

    /**
     * 平均延迟。
     */
    private double averageLatencyMs;
}

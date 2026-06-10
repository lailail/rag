package com.xm.rag.query.application;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Component;

/**
 * RAG 查询指标记录器。
 */
@Component
public class RagMetricsRecorder {

    /**
     * Gauge 数值缓存，避免重复注册同名指标。
     */
    private final ConcurrentHashMap<String, AtomicInteger> gaugeValues = new ConcurrentHashMap<>();

    /**
     * 指标注册表。
     */
    private final MeterRegistry meterRegistry;

    /**
     * 构造指标记录器。
     *
     * @param meterRegistry 指标注册表
     */
    public RagMetricsRecorder(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    /**
     * 记录查询总数。
     */
    public void recordQueryTotal() {
        Counter.builder("rag_query_total")
            .description("RAG 查询总次数")
            .register(meterRegistry)
            .increment();
    }

    /**
     * 记录查询成功总数。
     */
    public void recordQuerySuccess() {
        Counter.builder("rag_query_success_total")
            .description("RAG 查询成功总次数")
            .register(meterRegistry)
            .increment();
    }

    /**
     * 记录查询失败总数。
     */
    public void recordQueryFailed() {
        Counter.builder("rag_query_failed_total")
            .description("RAG 查询失败总次数")
            .register(meterRegistry)
            .increment();
    }

    /**
     * 记录无答案总数。
     */
    public void recordNoAnswer() {
        Counter.builder("rag_query_no_answer_total")
            .description("RAG 无答案总次数")
            .register(meterRegistry)
            .increment();
    }

    /**
     * 记录回退总数。
     */
    public void recordFallback() {
        Counter.builder("rag_query_fallback_total")
            .description("RAG 回退总次数")
            .register(meterRegistry)
            .increment();
    }

    /**
     * 记录阶段耗时。
     *
     * @param metricName 指标名称
     * @param latencyMs 耗时毫秒
     */
    public void recordLatency(String metricName, long latencyMs) {
        Timer.builder(metricName)
            .description("RAG 阶段耗时")
            .register(meterRegistry)
            .record(Math.max(latencyMs, 0L), TimeUnit.MILLISECONDS);
    }

    /**
     * 记录阶段候选数量。
     *
     * @param metricName 指标名称
     * @param value 数值
     */
    public void recordGaugeValue(String metricName, int value) {
        AtomicInteger gaugeValue = gaugeValues.computeIfAbsent(metricName, key -> {
            AtomicInteger holder = new AtomicInteger(0);
            meterRegistry.gauge(key, holder);
            return holder;
        });
        gaugeValue.set(Math.max(value, 0));
    }
}

package com.xm.rag.ingestion.application;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 解析失败决策结果。
 */
@Getter
@AllArgsConstructor
public class ParseFailureResult {

    /**
     * 任务当前状态。
     */
    private final String taskStatus;

    /**
     * 当前累计失败次数。
     */
    private final int retryCount;

    /**
     * 下次重试时间，只有待重试状态下才存在。
     */
    private final Instant nextRetryAt;

    /**
     * 死信时间，只有死信状态下才存在。
     */
    private final Instant deadLetteredAt;
}

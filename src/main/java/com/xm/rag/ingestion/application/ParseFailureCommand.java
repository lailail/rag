package com.xm.rag.ingestion.application;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 解析失败持久化命令。
 */
@Getter
@AllArgsConstructor
public class ParseFailureCommand {

    /**
     * 文档 ID。
     */
    private final String documentId;

    /**
     * 任务 ID。
     */
    private final String indexTaskId;

    /**
     * 失败原因。
     */
    private final String failureReason;

    /**
     * 当前时间。
     */
    private final Instant now;

    /**
     * 最大尝试次数。
     */
    private final int maxRetryCount;

    /**
     * 重试退避秒数。
     */
    private final long retryBackoffSeconds;
}

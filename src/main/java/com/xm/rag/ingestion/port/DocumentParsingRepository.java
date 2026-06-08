package com.xm.rag.ingestion.port;

import com.xm.rag.ingestion.application.ParsePersistenceCommand;
import com.xm.rag.ingestion.domain.DocumentForParsing;
import java.time.Instant;
import java.util.Optional;

/**
 * 文档解析持久化端口。
 */
public interface DocumentParsingRepository {

    /**
     * 查询待解析文档。
     *
     * @param documentId 文档 ID
     * @param indexTaskId 任务 ID
     * @return 文档信息
     */
    Optional<DocumentForParsing> findDocumentForParsing(String documentId, String indexTaskId);

    /**
     * 标记任务进入解析中。
     *
     * @param indexTaskId 任务 ID
     * @param now 当前时间
     */
    void markTaskRunning(String indexTaskId, Instant now);

    /**
     * 持久化解析成功结果。
     *
     * @param command 解析持久化命令
     */
    void markTaskSucceeded(ParsePersistenceCommand command);

    /**
     * 标记任务解析失败。
     *
     * @param documentId 文档 ID
     * @param indexTaskId 任务 ID
     * @param failureReason 失败原因
     * @param now 当前时间
     */
    void markTaskFailed(String documentId, String indexTaskId, String failureReason, Instant now);
}

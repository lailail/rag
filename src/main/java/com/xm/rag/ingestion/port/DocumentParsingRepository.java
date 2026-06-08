package com.xm.rag.ingestion.port;

import com.xm.rag.ingestion.application.ParseFailureCommand;
import com.xm.rag.ingestion.application.ParseFailureResult;
import com.xm.rag.ingestion.application.ParsePersistenceCommand;
import com.xm.rag.ingestion.domain.DocumentForParsing;
import com.xm.rag.upload.domain.UploadCompletedEvent;
import java.time.Instant;
import java.util.List;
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
     * @param command 失败持久化命令
     * @return 失败决策结果
     */
    ParseFailureResult markTaskFailed(ParseFailureCommand command);

    /**
     * 为已解析文档创建切块任务骨架。
     *
     * @param document 文档信息
     * @param now 当前时间
     * @return 切块任务 ID
     */
    String createChunkTask(DocumentForParsing document, Instant now);

    /**
     * 查询当前已经到期的解析重试任务。
     *
     * @param now 当前时间
     * @param limit 批量数量
     * @return 可重试事件列表
     */
    List<UploadCompletedEvent> findRetryableParseEvents(Instant now, int limit);

    /**
     * 查询指定死信解析任务对应的重放事件。
     *
     * @param indexTaskId 任务 ID
     * @return 重放事件
     */
    Optional<UploadCompletedEvent> findDeadLetteredParseEvent(String indexTaskId);
}

package com.xm.rag.ingestion.application;

import com.xm.rag.chunk.domain.DocumentParsedEvent;
import com.xm.rag.chunk.port.DocumentParsedEventPublisher;
import com.xm.rag.ingestion.domain.DocumentForParsing;
import com.xm.rag.ingestion.domain.ParsedDocument;
import com.xm.rag.ingestion.port.DocumentBinaryStorage;
import com.xm.rag.ingestion.port.DocumentParser;
import com.xm.rag.ingestion.port.DocumentParsingRepository;
import com.xm.rag.upload.domain.UploadCompletedEvent;
import java.time.Clock;
import java.time.Instant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 文档解析应用服务。
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "rag.parse", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DocumentParseApplicationService {

    private static final int FAILURE_REASON_MAX_LENGTH = 512;

    private final DocumentParsingRepository repository;
    private final DocumentBinaryStorage binaryStorage;
    private final DocumentParser parser;
    private final Clock clock;
    private final DocumentParsedEventPublisher documentParsedEventPublisher;
    private final DocumentParseProperties properties;

    /**
     * 构造应用服务。
     *
     * @param repository 解析持久化仓储
     * @param binaryStorage 文档二进制读取端口
     * @param parser 文档解析端口
     * @param clock 系统时钟
     * @param documentParsedEventPublisher 文档解析完成事件发布器
     * @param properties 解析配置
     */
    public DocumentParseApplicationService(DocumentParsingRepository repository,
                                           DocumentBinaryStorage binaryStorage,
                                           DocumentParser parser,
                                           Clock clock,
                                           DocumentParsedEventPublisher documentParsedEventPublisher,
                                           DocumentParseProperties properties) {
        this.repository = repository;
        this.binaryStorage = binaryStorage;
        this.parser = parser;
        this.clock = clock;
        this.documentParsedEventPublisher = documentParsedEventPublisher;
        this.properties = properties;
    }

    /**
     * 处理上传完成事件。
     *
     * @param event 上传完成事件
     */
    public void processUploadCompletedEvent(UploadCompletedEvent event) {
        Instant now = clock.instant();

        log.info(
            "开始处理上传完成事件 tenantId={} kbId={} sessionId={} documentId={} indexTaskId={}",
            event.getTenantId(),
            event.getKbId(),
            event.getUploadSessionId(),
            event.getDocumentId(),
            event.getIndexTaskId()
        );

        // 先把任务切到 processing，确保后续失败时可以准确判断这次尝试的状态变迁。
        repository.markTaskRunning(event.getIndexTaskId(), now);

        try {
            DocumentForParsing document = repository.findDocumentForParsing(event.getDocumentId(), event.getIndexTaskId())
                .orElseThrow(() -> new IllegalArgumentException("未找到待解析文档: " + event.getDocumentId()));

            // 解析时统一通过存储端口读取对象，避免业务层感知 MinIO 细节。
            ParsedDocument parsedDocument = parser.parse(
                document,
                () -> binaryStorage.openStream(document.getBucket(), document.getObjectKey())
            );
            repository.markTaskSucceeded(new ParsePersistenceCommand(
                event.getIndexTaskId(),
                document,
                parsedDocument,
                now
            ));

            String chunkTaskId = repository.createChunkTask(document, now);
            documentParsedEventPublisher.publish(new DocumentParsedEvent(
                document.getTenantId(),
                document.getKbId(),
                document.getDocumentId(),
                chunkTaskId
            ));

            log.info(
                "文档解析成功 tenantId={} documentId={} indexTaskId={} parserName={} contentLength={} ocrApplied={} chunkTaskId={}",
                document.getTenantId(),
                document.getDocumentId(),
                event.getIndexTaskId(),
                parsedDocument.getParserName(),
                parsedDocument.getContentLength(),
                parsedDocument.isOcrApplied(),
                chunkTaskId
            );
        } catch (Exception exception) {
            // Phase 2 先把失败状态、重试次数和死信状态落库，由后续调度器承接真正的重试执行。
            ParseFailureResult failureResult = repository.markTaskFailed(new ParseFailureCommand(
                event.getDocumentId(),
                event.getIndexTaskId(),
                truncateFailureReason(exception.getMessage()),
                now,
                properties.getMaxRetryCount(),
                properties.getRetryBackoffSeconds()
            ));

            log.error(
                "文档解析失败 tenantId={} kbId={} sessionId={} documentId={} indexTaskId={} taskStatus={} retryCount={} nextRetryAt={} deadLetteredAt={} reason={}",
                event.getTenantId(),
                event.getKbId(),
                event.getUploadSessionId(),
                event.getDocumentId(),
                event.getIndexTaskId(),
                failureResult.getTaskStatus(),
                failureResult.getRetryCount(),
                failureResult.getNextRetryAt(),
                failureResult.getDeadLetteredAt(),
                truncateFailureReason(exception.getMessage()),
                exception
            );
        }
    }

    /**
     * 截断失败原因，避免数据库字段超长。
     *
     * @param failureReason 原始失败原因
     * @return 截断后的失败原因
     */
    private String truncateFailureReason(String failureReason) {
        if (failureReason == null || failureReason.isBlank()) {
            return "unknown parse failure";
        }
        if (failureReason.length() <= FAILURE_REASON_MAX_LENGTH) {
            return failureReason;
        }
        return failureReason.substring(0, FAILURE_REASON_MAX_LENGTH);
    }
}

package com.xm.rag.ingestion.application;

import com.xm.rag.ingestion.domain.DocumentForParsing;
import com.xm.rag.ingestion.domain.ParsedDocument;
import com.xm.rag.ingestion.port.DocumentBinaryStorage;
import com.xm.rag.ingestion.port.DocumentParser;
import com.xm.rag.ingestion.port.DocumentParsingRepository;
import com.xm.rag.upload.domain.UploadCompletedEvent;
import java.time.Clock;
import java.time.Instant;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 文档解析应用服务。
 */
@Service
@ConditionalOnProperty(prefix = "rag.parse", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DocumentParseApplicationService {

    private static final int FAILURE_REASON_MAX_LENGTH = 512;

    private final DocumentParsingRepository repository;
    private final DocumentBinaryStorage binaryStorage;
    private final DocumentParser parser;
    private final Clock clock;

    /**
     * 构造应用服务。
     *
     * @param repository 解析持久化仓储
     * @param binaryStorage 文档二进制读取端口
     * @param parser 文档解析端口
     * @param clock 系统时钟
     */
    public DocumentParseApplicationService(DocumentParsingRepository repository,
                                           DocumentBinaryStorage binaryStorage,
                                           DocumentParser parser,
                                           Clock clock) {
        this.repository = repository;
        this.binaryStorage = binaryStorage;
        this.parser = parser;
        this.clock = clock;
    }

    /**
     * 处理上传完成事件。
     *
     * @param event 上传完成事件
     */
    public void processUploadCompletedEvent(UploadCompletedEvent event) {
        Instant now = clock.instant();
        repository.markTaskRunning(event.indexTaskId(), now);

        try {
            DocumentForParsing document = repository.findDocumentForParsing(event.documentId(), event.indexTaskId())
                .orElseThrow(() -> new IllegalArgumentException("未找到待解析文档: " + event.documentId()));
            ParsedDocument parsedDocument = parser.parse(
                document,
                () -> binaryStorage.openStream(document.bucket(), document.objectKey())
            );
            repository.markTaskSucceeded(new ParsePersistenceCommand(
                event.indexTaskId(),
                document,
                parsedDocument,
                now
            ));
        } catch (Exception exception) {
            repository.markTaskFailed(
                event.documentId(),
                event.indexTaskId(),
                truncateFailureReason(exception.getMessage()),
                now
            );
            if (exception instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new IllegalStateException("文档解析失败", exception);
        }
    }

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

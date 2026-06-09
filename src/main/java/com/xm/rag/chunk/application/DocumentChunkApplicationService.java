package com.xm.rag.chunk.application;

import com.xm.rag.chunk.domain.ChunkDocument;
import com.xm.rag.chunk.domain.ChunkType;
import com.xm.rag.chunk.domain.ChunkedDocumentEvent;
import com.xm.rag.chunk.domain.DocumentParsedEvent;
import com.xm.rag.chunk.port.ChunkRepository;
import com.xm.rag.chunk.port.ChunkStrategy;
import com.xm.rag.chunk.port.ChunkedDocumentEventPublisher;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 切块应用服务骨架。
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "rag.chunk", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DocumentChunkApplicationService {

    private final ChunkRepository repository;
    private final ChunkStrategy chunkStrategy;
    private final ChunkedDocumentEventPublisher eventPublisher;
    private final Clock clock;
    private final ChunkProperties properties;

    /**
     * 构造切块应用服务。
     *
     * @param repository 切块仓储
     * @param chunkStrategy 切块策略
     * @param eventPublisher 切块完成事件发布器
     * @param clock 系统时钟
     * @param properties 切块配置
     */
    public DocumentChunkApplicationService(ChunkRepository repository,
                                           ChunkStrategy chunkStrategy,
                                           ChunkedDocumentEventPublisher eventPublisher,
                                           Clock clock,
                                           ChunkProperties properties) {
        this.repository = repository;
        this.chunkStrategy = chunkStrategy;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
        this.properties = properties;
    }

    /**
     * 处理文档解析完成事件。
     *
     * @param event 解析完成事件
     */
    public void processDocumentParsedEvent(DocumentParsedEvent event) {
        Instant now = clock.instant();
        log.info("开始处理切块任务 tenantId={} kbId={} documentId={} chunkTaskId={}",
            event.getTenantId(),
            event.getKbId(),
            event.getDocumentId(),
            event.getChunkTaskId()
        );

        repository.markChunkTaskRunning(event.getChunkTaskId(), now);

        try {
            ChunkSourceDocument sourceDocument = repository.findChunkSourceDocument(event.getDocumentId(), event.getChunkTaskId())
                .orElseThrow(() -> new IllegalArgumentException("未找到待切块源文档: " + event.getDocumentId()));

            List<ChunkDocument> chunks = chunkStrategy.chunk(sourceDocument, properties);
            String embedTaskId = repository.saveChunksAndCreateEmbedTask(
                new ChunkTaskCommand(event.getTenantId(), event.getKbId(), event.getDocumentId(), event.getChunkTaskId()),
                chunks,
                now
            );

            eventPublisher.publish(new ChunkedDocumentEvent(
                event.getTenantId(),
                event.getKbId(),
                event.getDocumentId(),
                event.getChunkTaskId(),
                embedTaskId,
                chunks.size()
            ));

            long parentCount = chunks.stream().filter(chunk -> chunk.getChunkType() == ChunkType.PARENT).count();
            long childCount = chunks.stream().filter(chunk -> chunk.getChunkType() == ChunkType.CHILD).count();
            log.info("切块任务处理完成 tenantId={} documentId={} chunkTaskId={} embedTaskId={} chunkCount={} parentCount={} childCount={}",
                event.getTenantId(),
                event.getDocumentId(),
                event.getChunkTaskId(),
                embedTaskId,
                chunks.size(),
                parentCount,
                childCount
            );
        } catch (Exception exception) {
            repository.markChunkTaskFailed(event.getChunkTaskId(), exception.getMessage(), now);
            log.error("切块任务处理失败 tenantId={} kbId={} documentId={} chunkTaskId={} reason={}",
                event.getTenantId(),
                event.getKbId(),
                event.getDocumentId(),
                event.getChunkTaskId(),
                exception.getMessage(),
                exception
            );
        }
    }
}

package com.xm.rag.embedding.application;

import com.xm.rag.chunk.domain.ChunkDocument;
import com.xm.rag.chunk.domain.ChunkType;
import com.xm.rag.chunk.domain.ChunkedDocumentEvent;
import com.xm.rag.embedding.domain.ChunkEmbeddedEvent;
import com.xm.rag.embedding.domain.ChunkEmbedding;
import com.xm.rag.embedding.port.ChunkEmbeddedEventPublisher;
import com.xm.rag.embedding.port.EmbeddingProvider;
import com.xm.rag.embedding.port.EmbeddingRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 文档向量化应用服务。
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "rag.embedding", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DocumentEmbeddingApplicationService {

    private final EmbeddingRepository repository;
    private final EmbeddingProvider embeddingProvider;
    private final ChunkEmbeddedEventPublisher eventPublisher;
    private final Clock clock;
    private final EmbeddingProperties properties;

    /**
     * 构造向量化应用服务。
     *
     * @param repository 向量化仓储
     * @param embeddingProvider 向量模型调用端口
     * @param eventPublisher 向量化完成事件发布器
     * @param clock 系统时钟
     * @param properties 向量化配置
     */
    public DocumentEmbeddingApplicationService(EmbeddingRepository repository,
                                               EmbeddingProvider embeddingProvider,
                                               ChunkEmbeddedEventPublisher eventPublisher,
                                               Clock clock,
                                               EmbeddingProperties properties) {
        this.repository = repository;
        this.embeddingProvider = embeddingProvider;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
        this.properties = properties;
    }

    /**
     * 处理切块完成事件。
     *
     * @param event 切块完成事件
     */
    public void processChunkedDocumentEvent(ChunkedDocumentEvent event) {
        Instant now = clock.instant();
        log.info("开始处理向量化任务 tenantId={} kbId={} documentId={} embedTaskId={} chunkTaskId={} chunkCount={}",
            event.getTenantId(),
            event.getKbId(),
            event.getDocumentId(),
            event.getEmbedTaskId(),
            event.getChunkTaskId(),
            event.getChunkCount()
        );

        repository.markEmbedTaskRunning(event.getEmbedTaskId(), now);

        try {
            List<ChunkDocument> childChunks = repository.findChildChunksForEmbedding(event.getDocumentId(), event.getEmbedTaskId())
                .stream()
                .filter(chunk -> chunk.getChunkType() == ChunkType.CHILD)
                .toList();
            if (childChunks.isEmpty()) {
                throw new IllegalStateException("未找到待向量化的子块");
            }

            List<ChunkEmbedding> embeddings = new ArrayList<>();
            for (int start = 0; start < childChunks.size(); start += properties.getBatchSize()) {
                int end = Math.min(childChunks.size(), start + properties.getBatchSize());
                List<ChunkDocument> batch = childChunks.subList(start, end);
                List<String> texts = batch.stream()
                    .map(ChunkDocument::getContentText)
                    .map(this::sanitizeText)
                    .toList();

                long batchStartNanos = System.nanoTime();
                List<List<Double>> vectors = embeddingProvider.embedDocuments(new EmbeddingRequest(
                    texts,
                    properties.getModel(),
                    properties.getDimensions()
                ));
                long latencyMillis = (System.nanoTime() - batchStartNanos) / 1_000_000L;

                if (vectors.size() != batch.size()) {
                    throw new IllegalStateException("向量结果数量与文本数量不一致");
                }

                log.info("向量批处理完成 provider={} model={} embedTaskId={} batchSize={} latencyMs={}",
                    properties.getProvider(),
                    properties.getModel(),
                    event.getEmbedTaskId(),
                    batch.size(),
                    latencyMillis
                );

                for (int index = 0; index < batch.size(); index++) {
                    ChunkDocument chunk = batch.get(index);
                    embeddings.add(new ChunkEmbedding(
                        chunk.getId(),
                        chunk.getTenantId(),
                        chunk.getKbId(),
                        chunk.getDocumentId(),
                        chunk.getFileName(),
                        chunk.getParentChunkId(),
                        chunk.getChunkType(),
                        chunk.getChunkOrder(),
                        chunk.getSectionPath(),
                        chunk.getContentText(),
                        chunk.getChunkStrategyVersion(),
                        properties.getModel(),
                        properties.getEmbeddingVersion(),
                        vectors.get(index).size(),
                        vectors.get(index)
                    ));
                }
            }

            String indexTaskId = repository.saveEmbeddingMetadataAndCreateIndexTask(
                new EmbeddingTaskCommand(event.getTenantId(), event.getKbId(), event.getDocumentId(), event.getEmbedTaskId()),
                embeddings,
                now
            );
            eventPublisher.publish(new ChunkEmbeddedEvent(
                event.getTenantId(),
                event.getKbId(),
                event.getDocumentId(),
                event.getEmbedTaskId(),
                indexTaskId,
                embeddings
            ));

            log.info("向量化任务处理完成 tenantId={} documentId={} embedTaskId={} indexTaskId={} chunkCount={} model={} embeddingVersion={}",
                event.getTenantId(),
                event.getDocumentId(),
                event.getEmbedTaskId(),
                indexTaskId,
                embeddings.size(),
                properties.getModel(),
                properties.getEmbeddingVersion()
            );
        } catch (Exception exception) {
            repository.markEmbedTaskFailed(event.getEmbedTaskId(), exception.getMessage(), now);
            log.error("向量化任务处理失败 tenantId={} kbId={} documentId={} embedTaskId={} reason={}",
                event.getTenantId(),
                event.getKbId(),
                event.getDocumentId(),
                event.getEmbedTaskId(),
                exception.getMessage(),
                exception
            );
        }
    }

    /**
     * 清洗待向量化文本。
     *
     * @param text 原始文本
     * @return 清洗后的文本
     */
    private String sanitizeText(String text) {
        if (text == null) {
            return "";
        }
        return text.replaceAll("\\s+", " ").trim();
    }
}

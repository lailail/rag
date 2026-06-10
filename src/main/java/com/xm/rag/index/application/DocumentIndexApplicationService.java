package com.xm.rag.index.application;

import com.xm.rag.embedding.domain.ChunkEmbeddedEvent;
import com.xm.rag.embedding.domain.ChunkEmbedding;
import com.xm.rag.index.domain.ChunkIndexDocument;
import com.xm.rag.index.port.ChunkIndexWriter;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 文档索引应用服务。
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "rag.index", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DocumentIndexApplicationService {

    private final ChunkIndexWriter writer;
    private final Clock clock;
    private final IndexProperties properties;

    /**
     * 构造索引应用服务。
     *
     * @param writer 切块索引写入端口
     * @param clock 系统时钟
     * @param properties 索引配置
     */
    public DocumentIndexApplicationService(ChunkIndexWriter writer, Clock clock, IndexProperties properties) {
        this.writer = writer;
        this.clock = clock;
        this.properties = properties;
    }

    /**
     * 处理向量化完成事件。
     *
     * @param event 向量化完成事件
     */
    public void processChunkEmbeddedEvent(ChunkEmbeddedEvent event) {
        Instant now = clock.instant();
        List<ChunkIndexDocument> documents = event.getEmbeddings()
            .stream()
            .map(this::toIndexDocument)
            .toList();

        log.info("开始处理索引任务 tenantId={} kbId={} documentId={} embedTaskId={} indexTaskId={} chunkCount={} indexName={}",
            event.getTenantId(),
            event.getKbId(),
            event.getDocumentId(),
            event.getEmbedTaskId(),
            event.getIndexTaskId(),
            documents.size(),
            properties.getChunkIndexName()
        );

        writer.writeDocuments(
            new IndexTaskCommand(event.getTenantId(), event.getKbId(), event.getDocumentId(), event.getIndexTaskId()),
            documents,
            now
        );
    }

    /**
     * 将向量化结果转换为索引文档。
     *
     * @param embedding 切块向量结果
     * @return 索引文档
     */
    private ChunkIndexDocument toIndexDocument(ChunkEmbedding embedding) {
        return new ChunkIndexDocument(
            embedding.getChunkId(),
            embedding.getDocumentId(),
            embedding.getFileName(),
            embedding.getTenantId(),
            embedding.getKbId(),
            embedding.getParentChunkId(),
            embedding.getChunkType().name(),
            embedding.getChunkOrder(),
            embedding.getSectionPath(),
            embedding.getContentText(),
            embedding.getContentText() == null ? 0 : embedding.getContentText().length(),
            embedding.getEmbedding(),
            embedding.getChunkStrategyVersion(),
            embedding.getEmbeddingVersion(),
            properties.getIndexVersion()
        );
    }
}

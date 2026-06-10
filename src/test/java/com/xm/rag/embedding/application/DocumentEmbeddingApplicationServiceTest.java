package com.xm.rag.embedding.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xm.rag.chunk.domain.ChunkDocument;
import com.xm.rag.chunk.domain.ChunkType;
import com.xm.rag.chunk.domain.ChunkedDocumentEvent;
import com.xm.rag.embedding.domain.ChunkEmbeddedEvent;
import com.xm.rag.embedding.port.EmbeddingProvider;
import com.xm.rag.embedding.port.EmbeddingRepository;
import com.xm.rag.embedding.port.ChunkEmbeddedEventPublisher;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * 文档向量化应用服务测试。
 */
class DocumentEmbeddingApplicationServiceTest {

    /**
     * 验证切块完成事件会触发子块批量向量化并创建下游索引任务。
     */
    @Test
    void shouldEmbedChildChunksAndPublishChunkEmbeddedEvent() {
        EmbeddingRepository repository = mock(EmbeddingRepository.class);
        EmbeddingProvider embeddingProvider = mock(EmbeddingProvider.class);
        ChunkEmbeddedEventPublisher eventPublisher = mock(ChunkEmbeddedEventPublisher.class);
        Clock clock = Clock.fixed(Instant.parse("2026-06-09T13:00:00Z"), ZoneOffset.UTC);

        EmbeddingProperties properties = new EmbeddingProperties();
        properties.setProvider("dashscope");
        properties.setModel("text-embedding-v4");
        properties.setDimensions(1024);
        properties.setBatchSize(2);
        properties.setEmbeddingVersion("embedding-v1");

        List<ChunkDocument> childChunks = List.of(
            new ChunkDocument("chunk-1", "tenant-a", "kb-a", "doc-1", "制度A.pdf", "parent-1", ChunkType.CHILD, 1, "第一章", null, null, "第一段内容", 5, 5, "chunk-v1"),
            new ChunkDocument("chunk-2", "tenant-a", "kb-a", "doc-1", "制度A.pdf", "parent-1", ChunkType.CHILD, 2, "第一章", null, null, "第二段内容", 5, 5, "chunk-v1")
        );
        when(repository.findChildChunksForEmbedding("doc-1", "embed-task-1")).thenReturn(childChunks);
        when(embeddingProvider.embedDocuments(any(EmbeddingRequest.class)))
            .thenReturn(List.of(
                List.of(0.1d, 0.2d),
                List.of(0.3d, 0.4d)
            ));
        when(repository.saveEmbeddingMetadataAndCreateIndexTask(any(EmbeddingTaskCommand.class), any(), any()))
            .thenReturn("index-task-1");

        DocumentEmbeddingApplicationService service = new DocumentEmbeddingApplicationService(
            repository,
            embeddingProvider,
            eventPublisher,
            clock,
            properties
        );

        service.processChunkedDocumentEvent(new ChunkedDocumentEvent(
            "tenant-a",
            "kb-a",
            "doc-1",
            "chunk-task-1",
            "embed-task-1",
            2
        ));

        verify(repository).markEmbedTaskRunning("embed-task-1", clock.instant());
        verify(repository).saveEmbeddingMetadataAndCreateIndexTask(any(EmbeddingTaskCommand.class), any(), any());

        ArgumentCaptor<ChunkEmbeddedEvent> eventCaptor = ArgumentCaptor.forClass(ChunkEmbeddedEvent.class);
        verify(eventPublisher).publish(eventCaptor.capture());
        ChunkEmbeddedEvent publishedEvent = eventCaptor.getValue();
        assertThat(publishedEvent.getTenantId()).isEqualTo("tenant-a");
        assertThat(publishedEvent.getKbId()).isEqualTo("kb-a");
        assertThat(publishedEvent.getDocumentId()).isEqualTo("doc-1");
        assertThat(publishedEvent.getEmbedTaskId()).isEqualTo("embed-task-1");
        assertThat(publishedEvent.getIndexTaskId()).isEqualTo("index-task-1");
        assertThat(publishedEvent.getEmbeddings()).hasSize(2);
        assertThat(publishedEvent.getEmbeddings()).allMatch(embedding -> "制度A.pdf".equals(embedding.getFileName()));
    }
}

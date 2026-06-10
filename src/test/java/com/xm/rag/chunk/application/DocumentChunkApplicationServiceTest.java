package com.xm.rag.chunk.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xm.rag.chunk.domain.ChunkDocument;
import com.xm.rag.chunk.domain.ChunkType;
import com.xm.rag.chunk.domain.ChunkedDocumentEvent;
import com.xm.rag.chunk.domain.DocumentParsedEvent;
import com.xm.rag.chunk.port.ChunkRepository;
import com.xm.rag.chunk.port.ChunkStrategy;
import com.xm.rag.chunk.port.ChunkedDocumentEventPublisher;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * 切块应用服务测试。
 */
class DocumentChunkApplicationServiceTest {

    /**
     * 验证解析完成事件会触发真实切块、落库并创建下游 embed 任务。
     */
    @Test
    void shouldChunkParsedDocumentAndPublishChunkedEvent() {
        ChunkRepository repository = mock(ChunkRepository.class);
        ChunkStrategy chunkStrategy = mock(ChunkStrategy.class);
        ChunkedDocumentEventPublisher eventPublisher = mock(ChunkedDocumentEventPublisher.class);
        Clock clock = Clock.fixed(Instant.parse("2026-06-09T12:00:00Z"), ZoneOffset.UTC);

        ChunkProperties properties = new ChunkProperties();
        properties.setStrategyVersion("chunk-v1");

        ChunkSourceDocument sourceDocument = new ChunkSourceDocument(
            "tenant-a",
            "kb-a",
            "doc-1",
            "示例文档.pdf",
            "task-1",
            "示例文档",
            "第一节\n\n这是一段用于切块的内容。"
        );
        when(repository.findChunkSourceDocument("doc-1", "task-1")).thenReturn(Optional.of(sourceDocument));

        List<ChunkDocument> chunkDocuments = List.of(
            new ChunkDocument(
                "parent-1",
                "tenant-a",
                "kb-a",
                "doc-1",
                "示例文档.pdf",
                null,
                ChunkType.PARENT,
                1,
                "第一节",
                null,
                null,
                "这是一段用于切块的内容。",
                11,
                11,
                "chunk-v1"
            ),
            new ChunkDocument(
                "child-1",
                "tenant-a",
                "kb-a",
                "doc-1",
                "示例文档.pdf",
                "parent-1",
                ChunkType.CHILD,
                2,
                "第一节",
                null,
                null,
                "这是一段用于切块的内容。",
                11,
                11,
                "chunk-v1"
            )
        );
        when(chunkStrategy.chunk(sourceDocument, properties)).thenReturn(chunkDocuments);
        when(repository.saveChunksAndCreateEmbedTask(any(ChunkTaskCommand.class), any(), any()))
            .thenReturn("embed-task-1");

        DocumentChunkApplicationService service = new DocumentChunkApplicationService(
            repository,
            chunkStrategy,
            eventPublisher,
            clock,
            properties
        );

        service.processDocumentParsedEvent(new DocumentParsedEvent("tenant-a", "kb-a", "doc-1", "task-1"));

        verify(repository).markChunkTaskRunning("task-1", clock.instant());
        verify(repository).saveChunksAndCreateEmbedTask(any(ChunkTaskCommand.class), any(), any());

        ArgumentCaptor<ChunkedDocumentEvent> eventCaptor = ArgumentCaptor.forClass(ChunkedDocumentEvent.class);
        verify(eventPublisher).publish(eventCaptor.capture());
        ChunkedDocumentEvent publishedEvent = eventCaptor.getValue();
        assertThat(publishedEvent.getTenantId()).isEqualTo("tenant-a");
        assertThat(publishedEvent.getKbId()).isEqualTo("kb-a");
        assertThat(publishedEvent.getDocumentId()).isEqualTo("doc-1");
        assertThat(publishedEvent.getChunkTaskId()).isEqualTo("task-1");
        assertThat(publishedEvent.getEmbedTaskId()).isEqualTo("embed-task-1");
        assertThat(publishedEvent.getChunkCount()).isEqualTo(2);
    }
}

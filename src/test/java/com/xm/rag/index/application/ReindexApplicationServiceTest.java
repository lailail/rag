package com.xm.rag.index.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xm.rag.chunk.application.ChunkProperties;
import com.xm.rag.chunk.domain.DocumentParsedEvent;
import com.xm.rag.chunk.port.DocumentParsedEventPublisher;
import com.xm.rag.embedding.application.EmbeddingProperties;
import com.xm.rag.index.domain.ReindexDocumentState;
import com.xm.rag.index.port.ChunkIndexCleaner;
import com.xm.rag.index.port.DocumentReindexRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * 单文档重建应用服务测试。
 */
class ReindexApplicationServiceTest {

    /**
     * 验证版本变化时会清理旧数据并重新发起切块任务。
     */
    @Test
    void shouldCleanOldDataAndCreateChunkTaskWhenVersionChanged() {
        DocumentReindexRepository repository = mock(DocumentReindexRepository.class);
        ChunkIndexCleaner cleaner = mock(ChunkIndexCleaner.class);
        DocumentParsedEventPublisher publisher = mock(DocumentParsedEventPublisher.class);
        Clock clock = Clock.fixed(Instant.parse("2026-06-09T14:00:00Z"), ZoneOffset.UTC);

        ChunkProperties chunkProperties = new ChunkProperties();
        chunkProperties.setStrategyVersion("chunk-v2");
        EmbeddingProperties embeddingProperties = new EmbeddingProperties();
        embeddingProperties.setEmbeddingVersion("embedding-v2");
        IndexProperties indexProperties = new IndexProperties();
        indexProperties.setIndexVersion("index-v2");

        when(repository.findDocumentState("doc-1")).thenReturn(Optional.of(new ReindexDocumentState(
            "tenant-a",
            "kb-a",
            "doc-1",
            "parsed",
            true,
            "chunk-v1",
            "embedding-v1",
            "index-v1"
        )));
        when(repository.createChunkTaskForReindex(eq(new ReindexCommand(
            "tenant-a",
            "kb-a",
            "doc-1",
            "chunk-v2",
            "embedding-v2",
            "index-v2",
            false,
            "版本升级"
        )), eq(Instant.parse("2026-06-09T14:00:00Z")))).thenReturn("chunk-task-1");

        ReindexApplicationService service = new ReindexApplicationService(
            repository,
            cleaner,
            publisher,
            chunkProperties,
            embeddingProperties,
            indexProperties,
            clock
        );

        ReindexResult result = service.reindexDocument(new ReindexCommand(
            "tenant-a",
            "kb-a",
            "doc-1",
            "chunk-v2",
            "embedding-v2",
            "index-v2",
            false,
            "版本升级"
        ));

        verify(cleaner).deleteDocumentIndex("tenant-a", "kb-a", "doc-1");
        verify(repository).deleteExistingMetadata("tenant-a", "kb-a", "doc-1");
        ArgumentCaptor<DocumentParsedEvent> eventCaptor = ArgumentCaptor.forClass(DocumentParsedEvent.class);
        verify(publisher).publish(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getChunkTaskId()).isEqualTo("chunk-task-1");
        assertThat(result.getChunkTaskId()).isEqualTo("chunk-task-1");
    }

    /**
     * 验证版本不变且未强制时会拒绝重建。
     */
    @Test
    void shouldRejectReindexWhenVersionUnchangedAndForceDisabled() {
        DocumentReindexRepository repository = mock(DocumentReindexRepository.class);
        ChunkIndexCleaner cleaner = mock(ChunkIndexCleaner.class);
        DocumentParsedEventPublisher publisher = mock(DocumentParsedEventPublisher.class);
        Clock clock = Clock.fixed(Instant.parse("2026-06-09T14:00:00Z"), ZoneOffset.UTC);

        ChunkProperties chunkProperties = new ChunkProperties();
        chunkProperties.setStrategyVersion("chunk-v1");
        EmbeddingProperties embeddingProperties = new EmbeddingProperties();
        embeddingProperties.setEmbeddingVersion("embedding-v1");
        IndexProperties indexProperties = new IndexProperties();
        indexProperties.setIndexVersion("index-v1");

        when(repository.findDocumentState("doc-1")).thenReturn(Optional.of(new ReindexDocumentState(
            "tenant-a",
            "kb-a",
            "doc-1",
            "parsed",
            true,
            "chunk-v1",
            "embedding-v1",
            "index-v1"
        )));

        ReindexApplicationService service = new ReindexApplicationService(
            repository,
            cleaner,
            publisher,
            chunkProperties,
            embeddingProperties,
            indexProperties,
            clock
        );

        assertThatThrownBy(() -> service.reindexDocument(new ReindexCommand(
            "tenant-a",
            "kb-a",
            "doc-1",
            "chunk-v1",
            "embedding-v1",
            "index-v1",
            false,
            "重复触发"
        ))).isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("force=true");
    }

    /**
     * 验证请求版本与当前运行版本不一致时会阻止执行。
     */
    @Test
    void shouldRejectReindexWhenRequestedVersionDoesNotMatchRuntimeConfig() {
        DocumentReindexRepository repository = mock(DocumentReindexRepository.class);
        ChunkIndexCleaner cleaner = mock(ChunkIndexCleaner.class);
        DocumentParsedEventPublisher publisher = mock(DocumentParsedEventPublisher.class);
        Clock clock = Clock.fixed(Instant.parse("2026-06-09T14:00:00Z"), ZoneOffset.UTC);

        ChunkProperties chunkProperties = new ChunkProperties();
        chunkProperties.setStrategyVersion("chunk-v2");
        EmbeddingProperties embeddingProperties = new EmbeddingProperties();
        embeddingProperties.setEmbeddingVersion("embedding-v2");
        IndexProperties indexProperties = new IndexProperties();
        indexProperties.setIndexVersion("index-v2");

        ReindexApplicationService service = new ReindexApplicationService(
            repository,
            cleaner,
            publisher,
            chunkProperties,
            embeddingProperties,
            indexProperties,
            clock
        );

        assertThatThrownBy(() -> service.reindexDocument(new ReindexCommand(
            "tenant-a",
            "kb-a",
            "doc-1",
            "chunk-v1",
            "embedding-v2",
            "index-v2",
            true,
            "错误版本"
        ))).isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("目标切块版本");
    }
}

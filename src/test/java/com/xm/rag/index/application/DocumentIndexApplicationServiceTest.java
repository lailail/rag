package com.xm.rag.index.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.xm.rag.embedding.domain.ChunkEmbeddedEvent;
import com.xm.rag.embedding.domain.ChunkEmbedding;
import com.xm.rag.index.domain.ChunkIndexDocument;
import com.xm.rag.index.port.ChunkIndexWriter;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * 文档索引应用服务测试。
 */
class DocumentIndexApplicationServiceTest {

    /**
     * 验证向量化完成事件会转换为索引文档并交给写入器。
     */
    @Test
    void shouldMapEmbeddedChunksToIndexDocumentsAndDelegateWriter() {
        ChunkIndexWriter writer = mock(ChunkIndexWriter.class);
        Clock clock = Clock.fixed(Instant.parse("2026-06-09T14:00:00Z"), ZoneOffset.UTC);

        IndexProperties properties = new IndexProperties();
        properties.setChunkIndexName("rag-chunk-index");
        properties.setIndexVersion("index-v1");

        DocumentIndexApplicationService service = new DocumentIndexApplicationService(writer, clock, properties);
        ChunkEmbeddedEvent event = new ChunkEmbeddedEvent(
            "tenant-a",
            "kb-a",
            "doc-1",
            "embed-task-1",
            "index-task-1",
            List.of(
                new ChunkEmbedding(
                    "chunk-1",
                    "tenant-a",
                    "kb-a",
                    "doc-1",
                    "制度A.pdf",
                    "parent-1",
                    com.xm.rag.chunk.domain.ChunkType.CHILD,
                    1,
                    "第一章",
                    "第一段内容",
                    "chunk-v1",
                    "text-embedding-v4",
                    "embedding-v1",
                    2,
                    List.of(0.1d, 0.2d)
                )
            )
        );

        service.processChunkEmbeddedEvent(event);

        ArgumentCaptor<List<ChunkIndexDocument>> documentCaptor = ArgumentCaptor.forClass(List.class);
        verify(writer).writeDocuments(any(IndexTaskCommand.class), documentCaptor.capture(), any());
        List<ChunkIndexDocument> documents = documentCaptor.getValue();
        assertThat(documents).hasSize(1);
        ChunkIndexDocument document = documents.get(0);
        assertThat(document.getChunkId()).isEqualTo("chunk-1");
        assertThat(document.getFileName()).isEqualTo("制度A.pdf");
        assertThat(document.getTenantId()).isEqualTo("tenant-a");
        assertThat(document.getKbId()).isEqualTo("kb-a");
        assertThat(document.getEmbeddingVersion()).isEqualTo("embedding-v1");
        assertThat(document.getIndexVersion()).isEqualTo("index-v1");
        assertThat(document.getEmbedding()).containsExactly(0.1d, 0.2d);
    }
}

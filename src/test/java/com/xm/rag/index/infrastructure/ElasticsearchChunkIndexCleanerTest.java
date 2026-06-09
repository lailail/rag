package com.xm.rag.index.infrastructure;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.xm.rag.index.application.IndexProperties;
import com.xm.rag.index.domain.ChunkIndexDocument;
import org.junit.jupiter.api.Test;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;

/**
 * Elasticsearch 切块索引清理器测试。
 */
class ElasticsearchChunkIndexCleanerTest {

    /**
     * 验证会按租户、知识库和文档维度删除历史索引文档。
     */
    @Test
    void shouldDeleteDocumentIndexByTenantKbAndDocument() {
        ElasticsearchOperations operations = mock(ElasticsearchOperations.class);
        IndexProperties properties = new IndexProperties();
        properties.setChunkIndexName("rag-chunk-index");

        ElasticsearchChunkIndexCleaner cleaner = new ElasticsearchChunkIndexCleaner(operations, properties);
        cleaner.deleteDocumentIndex("tenant-a", "kb-a", "doc-1");

        verify(operations).delete(any(), eq(ChunkIndexDocument.class), eq(IndexCoordinates.of("rag-chunk-index")));
    }
}

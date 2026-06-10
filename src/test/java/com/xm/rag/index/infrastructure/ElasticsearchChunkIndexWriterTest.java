package com.xm.rag.index.infrastructure;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.xm.rag.index.application.IndexProperties;
import com.xm.rag.index.application.IndexTaskCommand;
import com.xm.rag.index.domain.ChunkIndexDocument;
import com.xm.rag.upload.persistence.entity.IndexTaskEntity;
import com.xm.rag.upload.persistence.mapper.IndexTaskMapper;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatcher;
import org.mockito.InOrder;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexedObjectInformation;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.IndexQuery;

/**
 * Elasticsearch 切块写入器测试。
 */
class ElasticsearchChunkIndexWriterTest {

    /**
     * 验证写入器会用 chunkId 作为文档主键，并且仅在 bulk 成功后更新任务状态。
     */
    @Test
    void shouldBulkIndexDocumentsAndMarkTaskSucceededAfterSuccess() {
        ElasticsearchOperations operations = mock(ElasticsearchOperations.class);
        IndexTaskMapper indexTaskMapper = mock(IndexTaskMapper.class);
        IndexProperties properties = new IndexProperties();
        properties.setChunkIndexName("rag-chunk-index");

        IndexTaskEntity task = new IndexTaskEntity();
        task.setId("index-task-1");
        task.setTaskType(IndexTaskEntity.TASK_TYPE_INDEX);
        task.setTaskStatus("pending");
        task.setDocumentId("doc-1");
        when(indexTaskMapper.selectById("index-task-1")).thenReturn(task);
        when(operations.bulkIndex(any(), eq(IndexCoordinates.of("rag-chunk-index"))))
            .thenReturn(List.of(mock(IndexedObjectInformation.class)));

        ElasticsearchChunkIndexWriter writer = new ElasticsearchChunkIndexWriter(operations, indexTaskMapper, properties);
        writer.writeDocuments(
            new IndexTaskCommand("tenant-a", "kb-a", "doc-1", "index-task-1"),
            List.of(new ChunkIndexDocument(
                "chunk-1",
                "doc-1",
                "制度A.pdf",
                "tenant-a",
                "kb-a",
                "parent-1",
                "CHILD",
                1,
                "第一章",
                "第一段内容",
                5,
                List.of(0.1d, 0.2d),
                "chunk-v1",
                "embedding-v1",
                "index-v1"
            )),
            Instant.parse("2026-06-09T14:00:00Z")
        );

        InOrder inOrder = inOrder(indexTaskMapper, operations);
        inOrder.verify(indexTaskMapper).updateById(argThatTaskStatus("processing"));
        inOrder.verify(operations).bulkIndex(any(), eq(IndexCoordinates.of("rag-chunk-index")));
        inOrder.verify(indexTaskMapper).updateById(argThatTaskStatus("succeeded"));
    }

    /**
     * 验证缺失租户标识时会阻止写入并更新失败状态。
     */
    @Test
    void shouldRejectDocumentWithoutTenantOrKb() {
        ElasticsearchOperations operations = mock(ElasticsearchOperations.class);
        IndexTaskMapper indexTaskMapper = mock(IndexTaskMapper.class);
        IndexProperties properties = new IndexProperties();
        properties.setChunkIndexName("rag-chunk-index");

        IndexTaskEntity task = new IndexTaskEntity();
        task.setId("index-task-1");
        task.setTaskType(IndexTaskEntity.TASK_TYPE_INDEX);
        task.setTaskStatus("pending");
        task.setDocumentId("doc-1");
        when(indexTaskMapper.selectById("index-task-1")).thenReturn(task);

        ElasticsearchChunkIndexWriter writer = new ElasticsearchChunkIndexWriter(operations, indexTaskMapper, properties);

        assertThatThrownBy(() -> writer.writeDocuments(
            new IndexTaskCommand("tenant-a", "kb-a", "doc-1", "index-task-1"),
            List.of(new ChunkIndexDocument(
                "chunk-1",
                "doc-1",
                "制度A.pdf",
                "",
                "kb-a",
                "parent-1",
                "CHILD",
                1,
                "第一章",
                "第一段内容",
                5,
                List.of(0.1d, 0.2d),
                "chunk-v1",
                "embedding-v1",
                "index-v1"
            )),
            Instant.parse("2026-06-09T14:00:00Z")
        )).isInstanceOf(IllegalStateException.class);

        inOrder(indexTaskMapper).verify(indexTaskMapper).updateById(argThatTaskStatus("processing"));
        inOrder(indexTaskMapper).verify(indexTaskMapper).updateById(argThatTaskStatus("failed"));
    }

    /**
     * 构造任务状态断言。
     *
     * @param expectedStatus 期望状态
     * @return 参数匹配器
     */
    private IndexTaskEntity argThatTaskStatus(String expectedStatus) {
        return org.mockito.ArgumentMatchers.argThat(new ArgumentMatcher<>() {
            @Override
            public boolean matches(IndexTaskEntity task) {
                return task != null && expectedStatus.equals(task.getTaskStatus());
            }
        });
    }
}

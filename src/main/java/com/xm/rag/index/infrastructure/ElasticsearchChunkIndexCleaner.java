package com.xm.rag.index.infrastructure;

import com.xm.rag.index.application.IndexProperties;
import com.xm.rag.index.domain.ChunkIndexDocument;
import com.xm.rag.index.port.ChunkIndexCleaner;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.Criteria;
import org.springframework.data.elasticsearch.core.query.CriteriaQuery;
import org.springframework.data.elasticsearch.core.query.DeleteQuery;
import org.springframework.stereotype.Component;

/**
 * 基于 ElasticsearchOperations 的切块索引清理器。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "rag.index", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ElasticsearchChunkIndexCleaner implements ChunkIndexCleaner {

    private final ElasticsearchOperations operations;
    private final IndexProperties properties;

    /**
     * 构造索引清理器。
     *
     * @param operations Elasticsearch 操作端口
     * @param properties 索引配置
     */
    public ElasticsearchChunkIndexCleaner(ElasticsearchOperations operations, IndexProperties properties) {
        this.operations = operations;
        this.properties = properties;
    }

    @Override
    public void deleteDocumentIndex(String tenantId, String kbId, String documentId) {
        Criteria criteria = Criteria.where("tenantId").is(tenantId)
            .and("kbId").is(kbId)
            .and("documentId").is(documentId);
        DeleteQuery deleteQuery = DeleteQuery.builder(new CriteriaQuery(criteria)).build();

        log.warn("开始清理历史索引文档 tenantId={} kbId={} documentId={} indexName={}",
            tenantId,
            kbId,
            documentId,
            properties.getChunkIndexName()
        );
        operations.delete(
            deleteQuery,
            ChunkIndexDocument.class,
            IndexCoordinates.of(properties.getChunkIndexName())
        );
        log.warn("历史索引文档清理完成 tenantId={} kbId={} documentId={} indexName={}",
            tenantId,
            kbId,
            documentId,
            properties.getChunkIndexName()
        );
    }
}

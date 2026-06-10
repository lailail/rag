package com.xm.rag.index.infrastructure;

import com.xm.rag.index.application.IndexProperties;
import com.xm.rag.index.application.IndexTaskCommand;
import com.xm.rag.index.domain.ChunkIndexDocument;
import com.xm.rag.index.port.ChunkIndexWriter;
import com.xm.rag.upload.persistence.entity.IndexTaskEntity;
import com.xm.rag.upload.persistence.mapper.IndexTaskMapper;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexedObjectInformation;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.data.elasticsearch.core.query.IndexQuery;
import org.springframework.data.elasticsearch.core.query.IndexQueryBuilder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 基于 ElasticsearchOperations 的切块索引写入器。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "rag.index", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ElasticsearchChunkIndexWriter implements ChunkIndexWriter {

    private final ElasticsearchOperations operations;
    private final IndexTaskMapper indexTaskMapper;
    private final IndexProperties properties;

    /**
     * 构造切块索引写入器。
     *
     * @param operations Elasticsearch 操作端口
     * @param indexTaskMapper 任务持久化 Mapper
     * @param properties 索引配置
     */
    public ElasticsearchChunkIndexWriter(ElasticsearchOperations operations,
                                         IndexTaskMapper indexTaskMapper,
                                         IndexProperties properties) {
        this.operations = operations;
        this.indexTaskMapper = indexTaskMapper;
        this.properties = properties;
    }

    @Override
    @Transactional
    public void writeDocuments(IndexTaskCommand command, List<ChunkIndexDocument> documents, Instant now) {
        IndexTaskEntity task = requireIndexTask(command.getIndexTaskId());
        LocalDateTime nowTime = toLocalDateTime(now);

        IndexTaskEntity processingTask = copyTask(task);
        processingTask.setTaskStatus("processing");
        processingTask.setFailureReason(null);
        processingTask.setNextRetryAt(null);
        processingTask.setDeadLetteredAt(null);
        processingTask.setUpdatedAt(nowTime);
        indexTaskMapper.updateById(processingTask);

        try {
            validateDocuments(command, documents);

            List<IndexQuery> indexQueries = documents.stream()
                .map(this::toIndexQuery)
                .toList();

            log.info("开始写入切块索引 tenantId={} kbId={} documentId={} indexTaskId={} indexName={} batchSize={}",
                command.getTenantId(),
                command.getKbId(),
                command.getDocumentId(),
                command.getIndexTaskId(),
                properties.getChunkIndexName(),
                indexQueries.size()
            );

            List<IndexedObjectInformation> results = operations.bulkIndex(
                indexQueries,
                IndexCoordinates.of(properties.getChunkIndexName())
            );

            if (results.size() != indexQueries.size()) {
                throw new IllegalStateException("索引写入返回条数与请求条数不一致");
            }

            IndexTaskEntity succeededTask = copyTask(task);
            succeededTask.setTaskStatus("succeeded");
            succeededTask.setFailureReason(null);
            succeededTask.setUpdatedAt(nowTime);
            indexTaskMapper.updateById(succeededTask);

            log.info("切块索引写入完成 tenantId={} kbId={} documentId={} indexTaskId={} indexName={} successCount={}",
                command.getTenantId(),
                command.getKbId(),
                command.getDocumentId(),
                command.getIndexTaskId(),
                properties.getChunkIndexName(),
                results.size()
            );
        } catch (Exception exception) {
            IndexTaskEntity failedTask = copyTask(task);
            failedTask.setTaskStatus("failed");
            failedTask.setFailureReason(truncateFailureReason(exception.getMessage()));
            failedTask.setUpdatedAt(nowTime);
            indexTaskMapper.updateById(failedTask);

            log.error("切块索引写入失败 tenantId={} kbId={} documentId={} indexTaskId={} indexName={} reason={}",
                command.getTenantId(),
                command.getKbId(),
                command.getDocumentId(),
                command.getIndexTaskId(),
                properties.getChunkIndexName(),
                failedTask.getFailureReason(),
                exception
            );
            throw exception;
        }
    }

    /**
     * 校验索引任务与文档是否合法。
     *
     * @param command 索引任务命令
     * @param documents 待写入文档
     */
    private void validateDocuments(IndexTaskCommand command, List<ChunkIndexDocument> documents) {
        if (documents == null || documents.isEmpty()) {
            throw new IllegalStateException("没有可写入的切块索引文档");
        }

        for (ChunkIndexDocument document : documents) {
            if (isBlank(document.getTenantId()) || isBlank(document.getKbId())) {
                throw new IllegalStateException("索引文档缺少 tenantId 或 kbId");
            }
            if (isBlank(document.getChunkId())) {
                throw new IllegalStateException("索引文档缺少 chunkId");
            }
            if (isBlank(document.getFileName())) {
                throw new IllegalStateException("索引文档缺少 fileName");
            }
            if (!command.getDocumentId().equals(document.getDocumentId())) {
                throw new IllegalStateException("索引文档与任务 documentId 不一致");
            }
        }
    }

    /**
     * 将索引文档转换为 ES 写入请求。
     *
     * @param document 索引文档
     * @return ES 写入请求
     */
    private IndexQuery toIndexQuery(ChunkIndexDocument document) {
        Map<String, Object> source = new LinkedHashMap<>();
        source.put("chunkId", document.getChunkId());
        source.put("documentId", document.getDocumentId());
        source.put("fileName", document.getFileName());
        source.put("tenantId", document.getTenantId());
        source.put("kbId", document.getKbId());
        source.put("parentChunkId", document.getParentChunkId());
        source.put("chunkType", document.getChunkType());
        source.put("chunkOrder", document.getChunkOrder());
        source.put("sectionPath", document.getSectionPath());
        source.put("contentText", document.getContentText());
        source.put("contentLength", document.getContentLength());
        source.put("embedding", document.getEmbedding());
        source.put("chunkStrategyVersion", document.getChunkStrategyVersion());
        source.put("embeddingVersion", document.getEmbeddingVersion());
        source.put("indexVersion", document.getIndexVersion());

        return new IndexQueryBuilder()
            .withId(document.getChunkId())
            .withObject(source)
            .build();
    }

    /**
     * 查询并校验索引任务。
     *
     * @param indexTaskId 索引任务标识
     * @return 索引任务实体
     */
    private IndexTaskEntity requireIndexTask(String indexTaskId) {
        IndexTaskEntity task = indexTaskMapper.selectById(indexTaskId);
        if (task == null || !IndexTaskEntity.TASK_TYPE_INDEX.equals(task.getTaskType())) {
            throw new IllegalArgumentException("未找到索引任务: " + indexTaskId);
        }
        return task;
    }

    /**
     * 复制索引任务实体，避免一次流程中多次复用同一个可变对象。
     *
     * @param source 原始任务实体
     * @return 复制后的任务实体
     */
    private IndexTaskEntity copyTask(IndexTaskEntity source) {
        IndexTaskEntity target = new IndexTaskEntity();
        target.setId(source.getId());
        target.setTenantId(source.getTenantId());
        target.setKbId(source.getKbId());
        target.setDocumentId(source.getDocumentId());
        target.setTaskType(source.getTaskType());
        target.setTaskStatus(source.getTaskStatus());
        target.setRetryCount(source.getRetryCount());
        target.setFailureReason(source.getFailureReason());
        target.setTriggerSource(source.getTriggerSource());
        target.setNextRetryAt(source.getNextRetryAt());
        target.setDeadLetteredAt(source.getDeadLetteredAt());
        target.setCreatedAt(source.getCreatedAt());
        target.setUpdatedAt(source.getUpdatedAt());
        return target;
    }

    /**
     * 截断失败原因，避免超出表字段长度。
     *
     * @param failureReason 原始失败原因
     * @return 截断后的失败原因
     */
    private String truncateFailureReason(String failureReason) {
        if (failureReason == null || failureReason.isBlank()) {
            return "unknown index failure";
        }
        return failureReason.length() <= 512 ? failureReason : failureReason.substring(0, 512);
    }

    /**
     * 判断字符串是否为空白。
     *
     * @param value 待判断字符串
     * @return 是否为空白
     */
    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    /**
     * 转换为 UTC 本地时间。
     *
     * @param instant 时间点
     * @return 本地时间
     */
    private LocalDateTime toLocalDateTime(Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }
}

package com.xm.rag.embedding.persistence;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xm.rag.chunk.domain.ChunkDocument;
import com.xm.rag.chunk.domain.ChunkType;
import com.xm.rag.chunk.persistence.entity.ChunkMetaEntity;
import com.xm.rag.chunk.persistence.mapper.ChunkMetaMapper;
import com.xm.rag.embedding.application.EmbeddingTaskCommand;
import com.xm.rag.embedding.domain.ChunkEmbedding;
import com.xm.rag.embedding.persistence.entity.ChunkVectorIndexEntity;
import com.xm.rag.embedding.persistence.mapper.ChunkVectorIndexMapper;
import com.xm.rag.embedding.port.EmbeddingRepository;
import com.xm.rag.upload.persistence.entity.IndexTaskEntity;
import com.xm.rag.upload.persistence.mapper.IndexTaskMapper;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * 基于 MyBatis-Plus 的向量化持久化实现。
 */
@Slf4j
@Repository
@ConditionalOnProperty(prefix = "rag.embedding", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MybatisEmbeddingRepository implements EmbeddingRepository {

    private final ChunkMetaMapper chunkMetaMapper;
    private final ChunkVectorIndexMapper chunkVectorIndexMapper;
    private final IndexTaskMapper indexTaskMapper;

    /**
     * 构造仓储实现。
     *
     * @param chunkMetaMapper 切块元数据 Mapper
     * @param chunkVectorIndexMapper 向量元数据 Mapper
     * @param indexTaskMapper 任务 Mapper
     */
    public MybatisEmbeddingRepository(ChunkMetaMapper chunkMetaMapper,
                                      ChunkVectorIndexMapper chunkVectorIndexMapper,
                                      IndexTaskMapper indexTaskMapper) {
        this.chunkMetaMapper = chunkMetaMapper;
        this.chunkVectorIndexMapper = chunkVectorIndexMapper;
        this.indexTaskMapper = indexTaskMapper;
    }

    @Override
    public List<ChunkDocument> findChildChunksForEmbedding(String documentId, String embedTaskId) {
        IndexTaskEntity task = requireEmbedTask(embedTaskId);
        if (!documentId.equals(task.getDocumentId())) {
            throw new IllegalArgumentException("向量化任务与文档不匹配: " + embedTaskId);
        }

        return chunkMetaMapper.selectList(new LambdaQueryWrapper<ChunkMetaEntity>()
                .eq(ChunkMetaEntity::getDocumentId, documentId)
                .eq(ChunkMetaEntity::getChunkType, ChunkType.CHILD.name())
                .orderByAsc(ChunkMetaEntity::getChunkOrder))
            .stream()
            .map(this::toChunkDocument)
            .toList();
    }

    @Override
    @Transactional
    public void markEmbedTaskRunning(String embedTaskId, Instant now) {
        IndexTaskEntity task = requireEmbedTask(embedTaskId);
        task.setTaskStatus("processing");
        task.setFailureReason(null);
        task.setNextRetryAt(null);
        task.setDeadLetteredAt(null);
        task.setUpdatedAt(toLocalDateTime(now));
        indexTaskMapper.updateById(task);
        log.info("向量化任务进入 processing embedTaskId={} documentId={}", embedTaskId, task.getDocumentId());
    }

    @Override
    @Transactional
    public String saveEmbeddingMetadataAndCreateIndexTask(EmbeddingTaskCommand command, List<ChunkEmbedding> embeddings, Instant now) {
        LocalDateTime nowTime = toLocalDateTime(now);
        for (ChunkEmbedding embedding : embeddings) {
            ChunkVectorIndexEntity entity = new ChunkVectorIndexEntity();
            entity.setId(UUID.randomUUID().toString());
            entity.setTenantId(embedding.getTenantId());
            entity.setKbId(embedding.getKbId());
            entity.setDocumentId(embedding.getDocumentId());
            entity.setChunkId(embedding.getChunkId());
            entity.setEmbeddingModel(embedding.getEmbeddingModel());
            entity.setEmbeddingVersion(embedding.getEmbeddingVersion());
            entity.setVectorDimension(embedding.getVectorDimension());
            entity.setIndexVersion("index-v1");
            entity.setCreatedAt(nowTime);
            entity.setUpdatedAt(nowTime);
            chunkVectorIndexMapper.insert(entity);
        }

        IndexTaskEntity embedTask = requireEmbedTask(command.getEmbedTaskId());
        embedTask.setTaskStatus("succeeded");
        embedTask.setFailureReason(null);
        embedTask.setUpdatedAt(nowTime);
        indexTaskMapper.updateById(embedTask);

        String indexTaskId = UUID.randomUUID().toString();
        IndexTaskEntity indexTask = new IndexTaskEntity();
        indexTask.setId(indexTaskId);
        indexTask.setTenantId(command.getTenantId());
        indexTask.setKbId(command.getKbId());
        indexTask.setDocumentId(command.getDocumentId());
        indexTask.setTaskType(IndexTaskEntity.TASK_TYPE_INDEX);
        indexTask.setTaskStatus("pending");
        indexTask.setRetryCount(0);
        indexTask.setTriggerSource("embed_succeeded");
        indexTask.setCreatedAt(nowTime);
        indexTask.setUpdatedAt(nowTime);
        indexTaskMapper.insert(indexTask);

        log.info("向量元数据已落库并创建索引任务 tenantId={} documentId={} embedTaskId={} indexTaskId={} chunkCount={}",
            command.getTenantId(),
            command.getDocumentId(),
            command.getEmbedTaskId(),
            indexTaskId,
            embeddings.size()
        );
        return indexTaskId;
    }

    @Override
    @Transactional
    public void markEmbedTaskFailed(String embedTaskId, String failureReason, Instant now) {
        IndexTaskEntity task = requireEmbedTask(embedTaskId);
        task.setTaskStatus("failed");
        task.setFailureReason(truncateFailureReason(failureReason));
        task.setUpdatedAt(toLocalDateTime(now));
        indexTaskMapper.updateById(task);
        log.error("向量化任务更新为 failed embedTaskId={} documentId={} reason={}",
            embedTaskId,
            task.getDocumentId(),
            task.getFailureReason()
        );
    }

    /**
     * 校验并返回向量化任务。
     *
     * @param embedTaskId 向量化任务标识
     * @return 向量化任务
     */
    private IndexTaskEntity requireEmbedTask(String embedTaskId) {
        IndexTaskEntity task = indexTaskMapper.selectById(embedTaskId);
        if (task == null || !IndexTaskEntity.TASK_TYPE_EMBED.equals(task.getTaskType())) {
            throw new IllegalArgumentException("未找到向量化任务: " + embedTaskId);
        }
        return task;
    }

    /**
     * 转换切块实体为领域对象。
     *
     * @param entity 切块实体
     * @return 切块领域对象
     */
    private ChunkDocument toChunkDocument(ChunkMetaEntity entity) {
        return new ChunkDocument(
            entity.getId(),
            entity.getTenantId(),
            entity.getKbId(),
            entity.getDocumentId(),
            entity.getFileName(),
            entity.getParentChunkId(),
            ChunkType.valueOf(entity.getChunkType()),
            entity.getChunkOrder(),
            entity.getSectionPath(),
            entity.getPageStart(),
            entity.getPageEnd(),
            entity.getContentText(),
            entity.getContentLength(),
            entity.getTokenCount(),
            entity.getChunkStrategyVersion()
        );
    }

    /**
     * 截断失败原因。
     *
     * @param failureReason 原始失败原因
     * @return 截断后的失败原因
     */
    private String truncateFailureReason(String failureReason) {
        if (failureReason == null || failureReason.isBlank()) {
            return "unknown embedding failure";
        }
        return failureReason.length() <= 512 ? failureReason : failureReason.substring(0, 512);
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

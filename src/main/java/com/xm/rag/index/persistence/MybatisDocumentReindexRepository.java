package com.xm.rag.index.persistence;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xm.rag.chunk.persistence.entity.ChunkMetaEntity;
import com.xm.rag.chunk.persistence.mapper.ChunkMetaMapper;
import com.xm.rag.embedding.persistence.entity.ChunkVectorIndexEntity;
import com.xm.rag.embedding.persistence.mapper.ChunkVectorIndexMapper;
import com.xm.rag.index.application.ReindexCommand;
import com.xm.rag.index.domain.ReindexDocumentState;
import com.xm.rag.index.port.DocumentReindexRepository;
import com.xm.rag.ingestion.persistence.entity.DocumentParseResultEntity;
import com.xm.rag.ingestion.persistence.mapper.DocumentParseResultMapper;
import com.xm.rag.upload.persistence.entity.DocumentEntity;
import com.xm.rag.upload.persistence.entity.IndexTaskEntity;
import com.xm.rag.upload.persistence.mapper.DocumentMapper;
import com.xm.rag.upload.persistence.mapper.IndexTaskMapper;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * 基于 MyBatis-Plus 的单文档重建持久化实现。
 */
@Slf4j
@Repository
@ConditionalOnProperty(prefix = "rag.index", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MybatisDocumentReindexRepository implements DocumentReindexRepository {

    private final DocumentMapper documentMapper;
    private final DocumentParseResultMapper documentParseResultMapper;
    private final ChunkMetaMapper chunkMetaMapper;
    private final ChunkVectorIndexMapper chunkVectorIndexMapper;
    private final IndexTaskMapper indexTaskMapper;

    /**
     * 构造持久化实现。
     *
     * @param documentMapper 文档 Mapper
     * @param documentParseResultMapper 解析结果 Mapper
     * @param chunkMetaMapper 切块元数据 Mapper
     * @param chunkVectorIndexMapper 向量元数据 Mapper
     * @param indexTaskMapper 任务 Mapper
     */
    public MybatisDocumentReindexRepository(DocumentMapper documentMapper,
                                            DocumentParseResultMapper documentParseResultMapper,
                                            ChunkMetaMapper chunkMetaMapper,
                                            ChunkVectorIndexMapper chunkVectorIndexMapper,
                                            IndexTaskMapper indexTaskMapper) {
        this.documentMapper = documentMapper;
        this.documentParseResultMapper = documentParseResultMapper;
        this.chunkMetaMapper = chunkMetaMapper;
        this.chunkVectorIndexMapper = chunkVectorIndexMapper;
        this.indexTaskMapper = indexTaskMapper;
    }

    @Override
    public Optional<ReindexDocumentState> findDocumentState(String documentId) {
        DocumentEntity document = documentMapper.selectById(documentId);
        if (document == null) {
            return Optional.empty();
        }

        DocumentParseResultEntity parseResult = documentParseResultMapper.selectOne(new LambdaQueryWrapper<DocumentParseResultEntity>()
            .eq(DocumentParseResultEntity::getDocumentId, documentId)
            .eq(DocumentParseResultEntity::getParseStatus, "succeeded")
            .orderByDesc(DocumentParseResultEntity::getUpdatedAt)
            .last("LIMIT 1"));
        ChunkMetaEntity latestChunk = chunkMetaMapper.selectOne(new LambdaQueryWrapper<ChunkMetaEntity>()
            .eq(ChunkMetaEntity::getDocumentId, documentId)
            .orderByDesc(ChunkMetaEntity::getUpdatedAt)
            .last("LIMIT 1"));
        ChunkVectorIndexEntity latestVector = chunkVectorIndexMapper.selectOne(new LambdaQueryWrapper<ChunkVectorIndexEntity>()
            .eq(ChunkVectorIndexEntity::getDocumentId, documentId)
            .orderByDesc(ChunkVectorIndexEntity::getUpdatedAt)
            .last("LIMIT 1"));

        return Optional.of(new ReindexDocumentState(
            document.getTenantId(),
            document.getKbId(),
            document.getId(),
            document.getDocStatus(),
            parseResult != null,
            latestChunk == null ? null : latestChunk.getChunkStrategyVersion(),
            latestVector == null ? null : latestVector.getEmbeddingVersion(),
            latestVector == null ? null : latestVector.getIndexVersion()
        ));
    }

    @Override
    @Transactional
    public void deleteExistingMetadata(String tenantId, String kbId, String documentId) {
        int chunkDeleted = chunkMetaMapper.delete(new LambdaQueryWrapper<ChunkMetaEntity>()
            .eq(ChunkMetaEntity::getTenantId, tenantId)
            .eq(ChunkMetaEntity::getKbId, kbId)
            .eq(ChunkMetaEntity::getDocumentId, documentId));
        int vectorDeleted = chunkVectorIndexMapper.delete(new LambdaQueryWrapper<ChunkVectorIndexEntity>()
            .eq(ChunkVectorIndexEntity::getTenantId, tenantId)
            .eq(ChunkVectorIndexEntity::getKbId, kbId)
            .eq(ChunkVectorIndexEntity::getDocumentId, documentId));

        log.warn("单文档重建已清理历史元数据 tenantId={} kbId={} documentId={} deletedChunkRows={} deletedVectorRows={}",
            tenantId,
            kbId,
            documentId,
            chunkDeleted,
            vectorDeleted
        );
    }

    @Override
    @Transactional
    public String createChunkTaskForReindex(ReindexCommand command, Instant now) {
        String chunkTaskId = UUID.randomUUID().toString();
        LocalDateTime nowTime = toLocalDateTime(now);

        IndexTaskEntity task = new IndexTaskEntity();
        task.setId(chunkTaskId);
        task.setTenantId(command.getTenantId());
        task.setKbId(command.getKbId());
        task.setDocumentId(command.getDocumentId());
        task.setTaskType(IndexTaskEntity.TASK_TYPE_CHUNK);
        task.setTaskStatus("pending");
        task.setRetryCount(0);
        task.setTriggerSource("reindex_requested");
        task.setCreatedAt(nowTime);
        task.setUpdatedAt(nowTime);
        indexTaskMapper.insert(task);

        log.warn("单文档重建已创建新的切块任务 tenantId={} kbId={} documentId={} chunkTaskId={} reason={}",
            command.getTenantId(),
            command.getKbId(),
            command.getDocumentId(),
            chunkTaskId,
            command.getReason()
        );
        return chunkTaskId;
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

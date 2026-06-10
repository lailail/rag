package com.xm.rag.chunk.persistence;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xm.rag.chunk.application.ChunkSourceDocument;
import com.xm.rag.chunk.application.ChunkTaskCommand;
import com.xm.rag.chunk.domain.ChunkDocument;
import com.xm.rag.chunk.persistence.entity.ChunkMetaEntity;
import com.xm.rag.chunk.persistence.mapper.ChunkMetaMapper;
import com.xm.rag.chunk.port.ChunkRepository;
import com.xm.rag.ingestion.persistence.entity.DocumentParseResultEntity;
import com.xm.rag.ingestion.persistence.mapper.DocumentParseResultMapper;
import com.xm.rag.upload.persistence.entity.DocumentEntity;
import com.xm.rag.upload.persistence.entity.IndexTaskEntity;
import com.xm.rag.upload.persistence.mapper.DocumentMapper;
import com.xm.rag.upload.persistence.mapper.IndexTaskMapper;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * 基于 MyBatis-Plus 的切块持久化实现。
 */
@Slf4j
@Repository
@ConditionalOnProperty(prefix = "rag.chunk", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MybatisChunkRepository implements ChunkRepository {

    private final IndexTaskMapper indexTaskMapper;
    private final DocumentMapper documentMapper;
    private final DocumentParseResultMapper documentParseResultMapper;
    private final ChunkMetaMapper chunkMetaMapper;

    /**
     * 构造仓储实现。
     *
     * @param indexTaskMapper 任务 Mapper
     * @param documentMapper 文档 Mapper
     * @param documentParseResultMapper 解析结果 Mapper
     * @param chunkMetaMapper 切块元数据 Mapper
     */
    public MybatisChunkRepository(IndexTaskMapper indexTaskMapper,
                                  DocumentMapper documentMapper,
                                  DocumentParseResultMapper documentParseResultMapper,
                                  ChunkMetaMapper chunkMetaMapper) {
        this.indexTaskMapper = indexTaskMapper;
        this.documentMapper = documentMapper;
        this.documentParseResultMapper = documentParseResultMapper;
        this.chunkMetaMapper = chunkMetaMapper;
    }

    @Override
    public Optional<ChunkSourceDocument> findChunkSourceDocument(String documentId, String chunkTaskId) {
        IndexTaskEntity indexTask = indexTaskMapper.selectById(chunkTaskId);
        DocumentEntity document = documentMapper.selectById(documentId);
        if (indexTask == null || document == null || !documentId.equals(indexTask.getDocumentId())) {
            log.warn("查询待切块源文档失败 documentId={} chunkTaskId={} taskFound={} documentFound={}",
                documentId,
                chunkTaskId,
                indexTask != null,
                document != null
            );
            return Optional.empty();
        }

        DocumentParseResultEntity parseResult = documentParseResultMapper.selectOne(new LambdaQueryWrapper<DocumentParseResultEntity>()
            .eq(DocumentParseResultEntity::getDocumentId, documentId)
            .eq(DocumentParseResultEntity::getParseStatus, "succeeded")
            .orderByDesc(DocumentParseResultEntity::getUpdatedAt)
            .last("LIMIT 1"));
        if (parseResult == null) {
            log.warn("查询待切块解析结果失败 documentId={} chunkTaskId={}", documentId, chunkTaskId);
            return Optional.empty();
        }

        return Optional.of(new ChunkSourceDocument(
            document.getTenantId(),
            document.getKbId(),
            documentId,
            document.getFileName(),
            chunkTaskId,
            document.getFileName(),
            parseResult.getContentText()
        ));
    }

    @Override
    @Transactional
    public void markChunkTaskRunning(String chunkTaskId, Instant now) {
        IndexTaskEntity task = requireChunkTask(chunkTaskId);
        task.setTaskStatus("processing");
        task.setFailureReason(null);
        task.setNextRetryAt(null);
        task.setDeadLetteredAt(null);
        task.setUpdatedAt(toLocalDateTime(now));
        indexTaskMapper.updateById(task);
        log.info("切块任务进入 processing chunkTaskId={} documentId={}", chunkTaskId, task.getDocumentId());
    }

    @Override
    @Transactional
    public String saveChunksAndCreateEmbedTask(ChunkTaskCommand command, List<ChunkDocument> chunks, Instant now) {
        LocalDateTime nowTime = toLocalDateTime(now);
        for (ChunkDocument chunk : chunks) {
            ChunkMetaEntity entity = new ChunkMetaEntity();
            entity.setId(chunk.getId());
            entity.setTenantId(chunk.getTenantId());
            entity.setKbId(chunk.getKbId());
            entity.setDocumentId(chunk.getDocumentId());
            entity.setFileName(chunk.getFileName());
            entity.setParentChunkId(chunk.getParentChunkId());
            entity.setChunkType(chunk.getChunkType().name());
            entity.setChunkOrder(chunk.getChunkOrder());
            entity.setSectionPath(chunk.getSectionPath());
            entity.setPageStart(chunk.getPageStart());
            entity.setPageEnd(chunk.getPageEnd());
            entity.setContentText(chunk.getContentText());
            entity.setContentLength(chunk.getContentLength());
            entity.setTokenCount(chunk.getTokenCount());
            entity.setChunkStrategyVersion(chunk.getChunkStrategyVersion());
            entity.setCreatedAt(nowTime);
            entity.setUpdatedAt(nowTime);
            chunkMetaMapper.insert(entity);
        }

        IndexTaskEntity chunkTask = requireChunkTask(command.getChunkTaskId());
        chunkTask.setTaskStatus("succeeded");
        chunkTask.setFailureReason(null);
        chunkTask.setUpdatedAt(nowTime);
        indexTaskMapper.updateById(chunkTask);

        String embedTaskId = UUID.randomUUID().toString();
        IndexTaskEntity embedTask = new IndexTaskEntity();
        embedTask.setId(embedTaskId);
        embedTask.setTenantId(command.getTenantId());
        embedTask.setKbId(command.getKbId());
        embedTask.setDocumentId(command.getDocumentId());
        embedTask.setTaskType(IndexTaskEntity.TASK_TYPE_EMBED);
        embedTask.setTaskStatus("pending");
        embedTask.setRetryCount(0);
        embedTask.setTriggerSource("chunk_succeeded");
        embedTask.setCreatedAt(nowTime);
        embedTask.setUpdatedAt(nowTime);
        indexTaskMapper.insert(embedTask);

        log.info("切块结果已落库并创建 embedding 任务 tenantId={} documentId={} chunkTaskId={} embedTaskId={} chunkCount={} fileName={}",
            command.getTenantId(),
            command.getDocumentId(),
            command.getChunkTaskId(),
            embedTaskId,
            chunks.size(),
            chunks.isEmpty() ? null : chunks.get(0).getFileName()
        );
        return embedTaskId;
    }

    @Override
    @Transactional
    public void markChunkTaskFailed(String chunkTaskId, String failureReason, Instant now) {
        IndexTaskEntity task = requireChunkTask(chunkTaskId);
        task.setTaskStatus("failed");
        task.setFailureReason(truncateFailureReason(failureReason));
        task.setUpdatedAt(toLocalDateTime(now));
        indexTaskMapper.updateById(task);
        log.error("切块任务更新为 failed chunkTaskId={} documentId={} reason={}",
            chunkTaskId,
            task.getDocumentId(),
            task.getFailureReason()
        );
    }

    /**
     * 查询并校验切块任务。
     *
     * @param chunkTaskId 切块任务标识
     * @return 切块任务
     */
    private IndexTaskEntity requireChunkTask(String chunkTaskId) {
        IndexTaskEntity task = indexTaskMapper.selectById(chunkTaskId);
        if (task == null || !IndexTaskEntity.TASK_TYPE_CHUNK.equals(task.getTaskType())) {
            throw new IllegalArgumentException("未找到切块任务: " + chunkTaskId);
        }
        return task;
    }

    /**
     * 截断失败原因。
     *
     * @param failureReason 原始失败原因
     * @return 截断后的失败原因
     */
    private String truncateFailureReason(String failureReason) {
        if (failureReason == null || failureReason.isBlank()) {
            return "unknown chunk failure";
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

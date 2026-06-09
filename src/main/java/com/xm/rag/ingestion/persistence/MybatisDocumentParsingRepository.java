package com.xm.rag.ingestion.persistence;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xm.rag.ingestion.application.ParseFailureCommand;
import com.xm.rag.ingestion.application.ParseFailureResult;
import com.xm.rag.ingestion.application.ParsePersistenceCommand;
import com.xm.rag.ingestion.domain.DocumentForParsing;
import com.xm.rag.ingestion.persistence.entity.DocumentParseResultEntity;
import com.xm.rag.ingestion.persistence.mapper.DocumentParseResultMapper;
import com.xm.rag.ingestion.port.DocumentParsingRepository;
import com.xm.rag.upload.domain.UploadCompletedEvent;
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
 * 基于 MyBatis-Plus 的文档解析持久化实现。
 */
@Slf4j
@Repository
@ConditionalOnProperty(prefix = "rag.parse", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MybatisDocumentParsingRepository implements DocumentParsingRepository {

    private final DocumentMapper documentMapper;
    private final IndexTaskMapper indexTaskMapper;
    private final DocumentParseResultMapper documentParseResultMapper;
    private final ObjectMapper objectMapper;

    /**
     * 构造持久化实现。
     *
     * @param documentMapper 文档 mapper
     * @param indexTaskMapper 任务 mapper
     * @param documentParseResultMapper 解析结果 mapper
     * @param objectMapper JSON 序列化工具
     */
    public MybatisDocumentParsingRepository(DocumentMapper documentMapper,
                                            IndexTaskMapper indexTaskMapper,
                                            DocumentParseResultMapper documentParseResultMapper,
                                            ObjectMapper objectMapper) {
        this.documentMapper = documentMapper;
        this.indexTaskMapper = indexTaskMapper;
        this.documentParseResultMapper = documentParseResultMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public Optional<DocumentForParsing> findDocumentForParsing(String documentId, String indexTaskId) {
        DocumentEntity document = documentMapper.selectById(documentId);
        IndexTaskEntity indexTask = indexTaskMapper.selectById(indexTaskId);
        if (document == null || indexTask == null || !documentId.equals(indexTask.getDocumentId())) {
            log.warn("查询待解析文档失败 documentId={} indexTaskId={} documentFound={} taskFound={}",
                documentId,
                indexTaskId,
                document != null,
                indexTask != null
            );
            return Optional.empty();
        }
        log.info("查询待解析文档成功 tenantId={} documentId={} indexTaskId={}",
            document.getTenantId(),
            documentId,
            indexTaskId
        );
        return Optional.of(new DocumentForParsing(
            document.getId(),
            document.getTenantId(),
            document.getKbId(),
            document.getFileName(),
            document.getMimeType(),
            document.getMinioBucket(),
            document.getMinioObjectKey()
        ));
    }

    @Override
    @Transactional
    public void markTaskRunning(String indexTaskId, Instant now) {
        IndexTaskEntity indexTask = indexTaskMapper.selectById(indexTaskId);
        if (indexTask == null) {
            log.error("更新解析任务为 processing 失败，任务不存在 indexTaskId={}", indexTaskId);
            throw new IllegalArgumentException("未找到解析任务: " + indexTaskId);
        }
        indexTask.setTaskStatus("processing");
        indexTask.setNextRetryAt(null);
        indexTask.setUpdatedAt(toLocalDateTime(now));
        indexTaskMapper.updateById(indexTask);
        log.info("解析任务进入 processing indexTaskId={} documentId={}", indexTaskId, indexTask.getDocumentId());

        DocumentEntity document = documentMapper.selectById(indexTask.getDocumentId());
        if (document != null) {
            // 文档状态和任务状态需要同步推进，避免任务在跑但文档仍显示 uploaded。
            document.setDocStatus("parsing");
            document.setUpdatedAt(toLocalDateTime(now));
            documentMapper.updateById(document);
            log.info("文档状态更新为 parsing tenantId={} documentId={} indexTaskId={}",
                document.getTenantId(),
                document.getId(),
                indexTaskId
            );
        }
    }

    @Override
    @Transactional
    public void markTaskSucceeded(ParsePersistenceCommand command) {
        LocalDateTime now = toLocalDateTime(command.getNow());

        DocumentParseResultEntity parseResult = new DocumentParseResultEntity();
        parseResult.setId(UUID.randomUUID().toString());
        parseResult.setDocumentId(command.getDocument().getDocumentId());
        parseResult.setTenantId(command.getDocument().getTenantId());
        parseResult.setKbId(command.getDocument().getKbId());
        parseResult.setParserName(command.getParsedDocument().getParserName());
        parseResult.setContentText(command.getParsedDocument().getText());
        parseResult.setContentLength(command.getParsedDocument().getContentLength());
        parseResult.setMetadataJson(writeMetadataJson(command));
        parseResult.setOcrApplied(command.getParsedDocument().isOcrApplied());
        parseResult.setParseStatus("succeeded");
        parseResult.setCreatedAt(now);
        parseResult.setUpdatedAt(now);
        documentParseResultMapper.insert(parseResult);
        log.info("解析结果落库成功 tenantId={} documentId={} indexTaskId={} contentLength={}",
            command.getDocument().getTenantId(),
            command.getDocument().getDocumentId(),
            command.getIndexTaskId(),
            command.getParsedDocument().getContentLength()
        );

        IndexTaskEntity indexTask = indexTaskMapper.selectById(command.getIndexTaskId());
        if (indexTask == null) {
            log.error("更新解析任务为 succeeded 失败，任务不存在 indexTaskId={} documentId={}",
                command.getIndexTaskId(),
                command.getDocument().getDocumentId()
            );
            throw new IllegalArgumentException("未找到解析任务: " + command.getIndexTaskId());
        }
        indexTask.setTaskStatus("succeeded");
        indexTask.setFailureReason(null);
        indexTask.setNextRetryAt(null);
        indexTask.setDeadLetteredAt(null);
        indexTask.setUpdatedAt(now);
        indexTaskMapper.updateById(indexTask);
        log.info("解析任务更新为 succeeded indexTaskId={} documentId={}", command.getIndexTaskId(), indexTask.getDocumentId());

        DocumentEntity document = documentMapper.selectById(command.getDocument().getDocumentId());
        if (document == null) {
            log.error("更新文档为 parsed 失败，文档不存在 documentId={} indexTaskId={}",
                command.getDocument().getDocumentId(),
                command.getIndexTaskId()
            );
            throw new IllegalArgumentException("未找到文档: " + command.getDocument().getDocumentId());
        }
        document.setDocStatus("parsed");
        document.setUpdatedAt(now);
        documentMapper.updateById(document);
        log.info("文档状态更新为 parsed tenantId={} documentId={} indexTaskId={}",
            document.getTenantId(),
            document.getId(),
            command.getIndexTaskId()
        );
    }

    @Override
    @Transactional
    public ParseFailureResult markTaskFailed(ParseFailureCommand command) {
        IndexTaskEntity indexTask = indexTaskMapper.selectById(command.getIndexTaskId());
        if (indexTask == null) {
            log.error("更新解析失败状态失败，任务不存在 documentId={} indexTaskId={}",
                command.getDocumentId(),
                command.getIndexTaskId()
            );
            throw new IllegalArgumentException("未找到解析任务: " + command.getIndexTaskId());
        }

        Instant nextRetryAt = null;
        Instant deadLetteredAt = null;
        int currentRetryCount = indexTask.getRetryCount() != null ? indexTask.getRetryCount() : 0;
        int nextRetryCount = currentRetryCount + 1;
        LocalDateTime now = toLocalDateTime(command.getNow());

        // 先把失败原因和累计尝试次数固化下来，后续无论调度器还是人工补偿都能直接复用。
        indexTask.setRetryCount(nextRetryCount);
        indexTask.setFailureReason(command.getFailureReason());
        indexTask.setUpdatedAt(now);

        if (nextRetryCount >= command.getMaxRetryCount()) {
            deadLetteredAt = command.getNow();
            indexTask.setTaskStatus("dead_lettered");
            indexTask.setNextRetryAt(null);
            indexTask.setDeadLetteredAt(now);
        } else {
            nextRetryAt = command.getNow().plusSeconds(command.getRetryBackoffSeconds());
            indexTask.setTaskStatus("retry_pending");
            indexTask.setNextRetryAt(toLocalDateTime(nextRetryAt));
            indexTask.setDeadLetteredAt(null);
        }
        indexTaskMapper.updateById(indexTask);
        log.warn(
            "解析任务失败状态已更新 indexTaskId={} documentId={} taskStatus={} retryCount={} nextRetryAt={} deadLetteredAt={}",
            command.getIndexTaskId(),
            indexTask.getDocumentId(),
            indexTask.getTaskStatus(),
            nextRetryCount,
            nextRetryAt,
            deadLetteredAt
        );

        DocumentEntity document = documentMapper.selectById(command.getDocumentId());
        if (document != null) {
            document.setDocStatus("parse_failed");
            document.setUpdatedAt(now);
            documentMapper.updateById(document);
            log.warn("文档状态更新为 parse_failed tenantId={} documentId={} indexTaskId={}",
                document.getTenantId(),
                document.getId(),
                command.getIndexTaskId()
            );
        }

        return new ParseFailureResult(
            indexTask.getTaskStatus(),
            nextRetryCount,
            nextRetryAt,
            deadLetteredAt
        );
    }

    @Override
    @Transactional
    public String createChunkTask(DocumentForParsing document, Instant now) {
        String chunkTaskId = UUID.randomUUID().toString();
        LocalDateTime nowLocalDateTime = toLocalDateTime(now);

        IndexTaskEntity chunkTask = new IndexTaskEntity();
        chunkTask.setId(chunkTaskId);
        chunkTask.setTenantId(document.getTenantId());
        chunkTask.setKbId(document.getKbId());
        chunkTask.setDocumentId(document.getDocumentId());
        chunkTask.setTaskType(IndexTaskEntity.TASK_TYPE_CHUNK);
        chunkTask.setTaskStatus("pending");
        chunkTask.setRetryCount(0);
        chunkTask.setTriggerSource("parse_succeeded");
        chunkTask.setCreatedAt(nowLocalDateTime);
        chunkTask.setUpdatedAt(nowLocalDateTime);
        indexTaskMapper.insert(chunkTask);

        log.info("切块任务骨架创建完成 tenantId={} documentId={} chunkTaskId={}",
            document.getTenantId(),
            document.getDocumentId(),
            chunkTaskId
        );
        return chunkTaskId;
    }

    @Override
    public List<UploadCompletedEvent> findRetryableParseEvents(Instant now, int limit) {
        List<UploadCompletedEvent> events = indexTaskMapper.selectList(new LambdaQueryWrapper<IndexTaskEntity>()
                .eq(IndexTaskEntity::getTaskType, "parse")
                .eq(IndexTaskEntity::getTaskStatus, "retry_pending")
                .le(IndexTaskEntity::getNextRetryAt, toLocalDateTime(now))
                .orderByAsc(IndexTaskEntity::getNextRetryAt)
                .last("LIMIT " + limit))
            .stream()
            .map(this::toUploadCompletedEvent)
            .flatMap(Optional::stream)
            .toList();
        log.info("查询待重试解析任务 now={} limit={} count={}", now, limit, events.size());
        return events;
    }

    @Override
    public Optional<UploadCompletedEvent> findDeadLetteredParseEvent(String indexTaskId) {
        IndexTaskEntity indexTask = indexTaskMapper.selectById(indexTaskId);
        if (indexTask == null || !"parse".equals(indexTask.getTaskType()) || !"dead_lettered".equals(indexTask.getTaskStatus())) {
            log.warn("查询死信解析任务失败 indexTaskId={} found={}", indexTaskId, indexTask != null);
            return Optional.empty();
        }
        Optional<UploadCompletedEvent> event = toUploadCompletedEvent(indexTask);
        log.info("查询死信解析任务成功 indexTaskId={} found={}", indexTaskId, event.isPresent());
        return event;
    }

    /**
     * 将解析任务转换为上传完成事件，复用现有解析入口。
     *
     * @param indexTask 解析任务
     * @return 上传完成事件
     */
    private Optional<UploadCompletedEvent> toUploadCompletedEvent(IndexTaskEntity indexTask) {
        DocumentEntity document = documentMapper.selectById(indexTask.getDocumentId());
        if (document == null) {
            log.warn("构建解析重放事件失败，文档不存在 indexTaskId={} documentId={}", indexTask.getId(), indexTask.getDocumentId());
            return Optional.empty();
        }
        return Optional.of(new UploadCompletedEvent(
            resolveUploadSessionId(document.getMinioObjectKey(), indexTask.getId()),
            document.getTenantId(),
            document.getKbId(),
            document.getId(),
            indexTask.getId(),
            document.getMinioBucket(),
            document.getMinioObjectKey()
        ));
    }

    /**
     * 从对象键推导上传会话 ID，用于重试和补偿日志串联。
     *
     * @param objectKey MinIO 对象键
     * @param indexTaskId 任务 ID
     * @return 上传会话 ID
     */
    private String resolveUploadSessionId(String objectKey, String indexTaskId) {
        if (objectKey == null || objectKey.isBlank()) {
            return "replay-" + indexTaskId;
        }
        String[] segments = objectKey.split("/");
        if (segments.length >= 4 && "uploads".equals(segments[0])) {
            return segments[3];
        }
        return "replay-" + indexTaskId;
    }

    /**
     * 写入解析元数据 JSON。
     *
     * @param command 解析持久化命令
     * @return 元数据 JSON
     */
    private String writeMetadataJson(ParsePersistenceCommand command) {
        try {
            return objectMapper.writeValueAsString(command.getParsedDocument().getMetadata());
        } catch (JsonProcessingException exception) {
            log.error("序列化解析元数据失败 tenantId={} documentId={} indexTaskId={}",
                command.getDocument().getTenantId(),
                command.getDocument().getDocumentId(),
                command.getIndexTaskId(),
                exception
            );
            throw new IllegalStateException("序列化解析元数据失败", exception);
        }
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

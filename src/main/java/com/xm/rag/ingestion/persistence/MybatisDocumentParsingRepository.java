package com.xm.rag.ingestion.persistence;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xm.rag.ingestion.application.ParsePersistenceCommand;
import com.xm.rag.ingestion.domain.DocumentForParsing;
import com.xm.rag.ingestion.persistence.entity.DocumentParseResultEntity;
import com.xm.rag.ingestion.persistence.mapper.DocumentParseResultMapper;
import com.xm.rag.ingestion.port.DocumentParsingRepository;
import com.xm.rag.upload.persistence.entity.DocumentEntity;
import com.xm.rag.upload.persistence.entity.IndexTaskEntity;
import com.xm.rag.upload.persistence.mapper.DocumentMapper;
import com.xm.rag.upload.persistence.mapper.IndexTaskMapper;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * 基于 MyBatis-Plus 的文档解析持久化实现。
 */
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
            return Optional.empty();
        }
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
            throw new IllegalArgumentException("未找到解析任务: " + indexTaskId);
        }
        indexTask.setTaskStatus("processing");
        indexTaskMapper.updateById(indexTask);

        DocumentEntity document = documentMapper.selectById(indexTask.getDocumentId());
        if (document != null) {
            document.setDocStatus("parsing");
            document.setUpdatedAt(toLocalDateTime(now));
            documentMapper.updateById(document);
        }
    }

    @Override
    @Transactional
    public void markTaskSucceeded(ParsePersistenceCommand command) {
        LocalDateTime now = toLocalDateTime(command.now());

        DocumentParseResultEntity parseResult = new DocumentParseResultEntity();
        parseResult.setId(UUID.randomUUID().toString());
        parseResult.setDocumentId(command.document().documentId());
        parseResult.setTenantId(command.document().tenantId());
        parseResult.setKbId(command.document().kbId());
        parseResult.setParserName(command.parsedDocument().parserName());
        parseResult.setContentText(command.parsedDocument().text());
        parseResult.setContentLength(command.parsedDocument().contentLength());
        parseResult.setMetadataJson(writeMetadataJson(command));
        parseResult.setOcrApplied(command.parsedDocument().ocrApplied());
        parseResult.setParseStatus("succeeded");
        parseResult.setCreatedAt(now);
        parseResult.setUpdatedAt(now);
        documentParseResultMapper.insert(parseResult);

        IndexTaskEntity indexTask = indexTaskMapper.selectById(command.indexTaskId());
        if (indexTask == null) {
            throw new IllegalArgumentException("未找到解析任务: " + command.indexTaskId());
        }
        indexTask.setTaskStatus("succeeded");
        indexTaskMapper.updateById(indexTask);

        DocumentEntity document = documentMapper.selectById(command.document().documentId());
        if (document == null) {
            throw new IllegalArgumentException("未找到文档: " + command.document().documentId());
        }
        document.setDocStatus("parsed");
        document.setUpdatedAt(now);
        documentMapper.updateById(document);
    }

    @Override
    @Transactional
    public void markTaskFailed(String documentId, String indexTaskId, String failureReason, Instant now) {
        IndexTaskEntity indexTask = indexTaskMapper.selectById(indexTaskId);
        if (indexTask != null) {
            indexTask.setTaskStatus("failed");
            indexTaskMapper.updateById(indexTask);
        }

        DocumentEntity document = documentMapper.selectById(documentId);
        if (document != null) {
            document.setDocStatus("parse_failed");
            document.setUpdatedAt(toLocalDateTime(now));
            documentMapper.updateById(document);
        }
    }

    private String writeMetadataJson(ParsePersistenceCommand command) {
        try {
            return objectMapper.writeValueAsString(command.parsedDocument().metadata());
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("序列化解析元数据失败", exception);
        }
    }

    private LocalDateTime toLocalDateTime(Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }
}

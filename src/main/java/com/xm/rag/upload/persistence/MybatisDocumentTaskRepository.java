package com.xm.rag.upload.persistence;

import com.xm.rag.upload.domain.DocumentIndexTaskIds;
import com.xm.rag.upload.domain.UploadSession;
import com.xm.rag.upload.persistence.entity.DocumentEntity;
import com.xm.rag.upload.persistence.entity.IndexTaskEntity;
import com.xm.rag.upload.persistence.mapper.DocumentMapper;
import com.xm.rag.upload.persistence.mapper.IndexTaskMapper;
import com.xm.rag.upload.port.DocumentTaskRepository;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * 基于 MyBatis-Plus 的文档与任务仓储实现。
 */
@Slf4j
@Repository
@ConditionalOnProperty(prefix = "rag.upload", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MybatisDocumentTaskRepository implements DocumentTaskRepository {

    private final DocumentMapper documentMapper;
    private final IndexTaskMapper indexTaskMapper;

    /**
     * 构造仓储实现。
     *
     * @param documentMapper 文档 mapper
     * @param indexTaskMapper 任务 mapper
     */
    public MybatisDocumentTaskRepository(DocumentMapper documentMapper, IndexTaskMapper indexTaskMapper) {
        this.documentMapper = documentMapper;
        this.indexTaskMapper = indexTaskMapper;
    }

    @Override
    @Transactional
    public DocumentIndexTaskIds createDocumentAndTask(UploadSession session) {
        LocalDateTime now = LocalDateTime.now();
        String documentId = UUID.randomUUID().toString();
        String taskId = UUID.randomUUID().toString();

        log.info(
            "开始创建文档与索引任务 tenantId={} kbId={} sessionId={} documentId={} indexTaskId={}",
            session.getTenantId(),
            session.getKbId(),
            session.getSessionId(),
            documentId,
            taskId
        );

        DocumentEntity document = new DocumentEntity();
        document.setId(documentId);
        document.setTenantId(session.getTenantId());
        document.setKbId(session.getKbId());
        document.setFileName(session.getFileName());
        document.setMimeType(session.getContentType());
        document.setMinioBucket(session.getBucket());
        document.setMinioObjectKey(session.getFinalObjectKey());
        document.setFileSize(session.getFileSize());
        document.setDocStatus("uploaded");
        document.setCreatedAt(now);
        document.setUpdatedAt(now);
        documentMapper.insert(document);

        IndexTaskEntity indexTask = new IndexTaskEntity();
        indexTask.setId(taskId);
        indexTask.setTenantId(session.getTenantId());
        indexTask.setKbId(session.getKbId());
        indexTask.setDocumentId(documentId);
        indexTask.setTaskType("parse");
        indexTask.setTaskStatus("pending");
        indexTask.setRetryCount(0);
        indexTask.setTriggerSource("upload_complete");
        indexTask.setUpdatedAt(now);
        indexTask.setCreatedAt(now);
        indexTaskMapper.insert(indexTask);

        log.info(
            "文档与索引任务创建完成 tenantId={} kbId={} documentId={} indexTaskId={} taskType={} taskStatus={}",
            session.getTenantId(),
            session.getKbId(),
            documentId,
            taskId,
            indexTask.getTaskType(),
            indexTask.getTaskStatus()
        );

        return new DocumentIndexTaskIds(documentId, taskId);
    }
}

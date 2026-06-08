package com.xm.rag.ingestion.application;

import com.xm.rag.ingestion.port.DocumentParsingRepository;
import com.xm.rag.upload.domain.UploadCompletedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 死信解析任务补偿应用服务。
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "rag.parse", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ParseDeadLetterCompensationApplicationService {

    private final DocumentParsingRepository repository;
    private final DocumentParseApplicationService applicationService;

    /**
     * 构造补偿服务。
     *
     * @param repository 解析仓储
     * @param applicationService 解析应用服务
     */
    public ParseDeadLetterCompensationApplicationService(DocumentParsingRepository repository,
                                                         DocumentParseApplicationService applicationService) {
        this.repository = repository;
        this.applicationService = applicationService;
    }

    /**
     * 重放指定死信任务。
     *
     * @param indexTaskId 任务 ID
     */
    public void replayDeadLetteredTask(String indexTaskId) {
        UploadCompletedEvent event = repository.findDeadLetteredParseEvent(indexTaskId)
            .orElseThrow(() -> new IllegalArgumentException("未找到死信解析任务: " + indexTaskId));
        log.warn(
            "准备执行死信任务补偿 tenantId={} kbId={} sessionId={} documentId={} indexTaskId={}",
            event.getTenantId(),
            event.getKbId(),
            event.getUploadSessionId(),
            event.getDocumentId(),
            event.getIndexTaskId()
        );
        applicationService.processUploadCompletedEvent(event);
    }
}

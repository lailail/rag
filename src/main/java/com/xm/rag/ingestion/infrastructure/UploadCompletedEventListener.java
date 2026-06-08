package com.xm.rag.ingestion.infrastructure;

import com.xm.rag.ingestion.application.DocumentParseApplicationService;
import com.xm.rag.upload.domain.UploadCompletedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * 上传完成事件监听器。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "rag.parse", name = "enabled", havingValue = "true", matchIfMissing = true)
public class UploadCompletedEventListener {

    private final DocumentParseApplicationService applicationService;

    /**
     * 构造监听器。
     *
     * @param applicationService 解析应用服务
     */
    public UploadCompletedEventListener(DocumentParseApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    /**
     * 消费上传完成事件并进入解析流程。
     *
     * @param event 上传完成事件
     */
    @KafkaListener(
        topics = "${rag.upload.upload-completed-topic}",
        groupId = "${rag.parse.consumer-group}"
    )
    public void onUploadCompleted(UploadCompletedEvent event) {
        log.info(
            "收到上传完成事件 tenantId={} kbId={} sessionId={} documentId={} indexTaskId={}",
            event.getTenantId(),
            event.getKbId(),
            event.getUploadSessionId(),
            event.getDocumentId(),
            event.getIndexTaskId()
        );
        applicationService.processUploadCompletedEvent(event);
    }
}

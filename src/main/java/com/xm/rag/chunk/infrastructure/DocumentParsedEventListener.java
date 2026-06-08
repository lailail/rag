package com.xm.rag.chunk.infrastructure;

import com.xm.rag.chunk.application.DocumentChunkApplicationService;
import com.xm.rag.chunk.domain.DocumentParsedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * 文档解析完成事件监听器。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "rag.chunk", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DocumentParsedEventListener {

    private final DocumentChunkApplicationService applicationService;

    /**
     * 构造监听器。
     *
     * @param applicationService 切块应用服务
     */
    public DocumentParsedEventListener(DocumentChunkApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    /**
     * 消费文档解析完成事件。
     *
     * @param event 文档解析完成事件
     */
    @KafkaListener(
        topics = "${rag.chunk.document-parsed-topic}",
        groupId = "${rag.chunk.consumer-group}",
        properties = {
            "spring.json.trusted.packages=com.xm.rag.chunk.domain",
            "spring.json.value.default.type=com.xm.rag.chunk.domain.DocumentParsedEvent"
        }
    )
    public void onDocumentParsed(DocumentParsedEvent event) {
        log.info(
            "收到文档解析完成事件 tenantId={} kbId={} documentId={} chunkTaskId={}",
            event.getTenantId(),
            event.getKbId(),
            event.getDocumentId(),
            event.getChunkTaskId()
        );
        applicationService.processDocumentParsedEvent(event);
    }
}

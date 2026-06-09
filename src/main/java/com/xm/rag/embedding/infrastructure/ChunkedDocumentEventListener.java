package com.xm.rag.embedding.infrastructure;

import com.xm.rag.chunk.domain.ChunkedDocumentEvent;
import com.xm.rag.embedding.application.DocumentEmbeddingApplicationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * 切块完成事件监听器。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "rag.embedding", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ChunkedDocumentEventListener {

    private final DocumentEmbeddingApplicationService applicationService;

    /**
     * 构造监听器。
     *
     * @param applicationService 向量化应用服务
     */
    public ChunkedDocumentEventListener(DocumentEmbeddingApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    /**
     * 消费切块完成事件。
     *
     * @param event 切块完成事件
     */
    @KafkaListener(
        topics = "${rag.embedding.chunked-document-topic}",
        groupId = "${rag.embedding.consumer-group}",
        properties = {
            "spring.json.trusted.packages=com.xm.rag.chunk.domain",
            "spring.json.value.default.type=com.xm.rag.chunk.domain.ChunkedDocumentEvent"
        }
    )
    public void onChunkedDocument(ChunkedDocumentEvent event) {
        log.info("收到切块完成事件 tenantId={} kbId={} documentId={} embedTaskId={} chunkCount={}",
            event.getTenantId(),
            event.getKbId(),
            event.getDocumentId(),
            event.getEmbedTaskId(),
            event.getChunkCount()
        );
        applicationService.processChunkedDocumentEvent(event);
    }
}

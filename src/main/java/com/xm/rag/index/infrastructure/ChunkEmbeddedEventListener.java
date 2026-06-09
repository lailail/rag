package com.xm.rag.index.infrastructure;

import com.xm.rag.embedding.domain.ChunkEmbeddedEvent;
import com.xm.rag.index.application.DocumentIndexApplicationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * 向量化完成事件监听器。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "rag.index", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ChunkEmbeddedEventListener {

    private final DocumentIndexApplicationService applicationService;

    /**
     * 构造监听器。
     *
     * @param applicationService 索引应用服务
     */
    public ChunkEmbeddedEventListener(DocumentIndexApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    /**
     * 消费向量化完成事件。
     *
     * @param event 向量化完成事件
     */
    @KafkaListener(
        topics = "${rag.index.chunk-embedded-topic}",
        groupId = "${rag.index.consumer-group}",
        properties = {
            "spring.json.trusted.packages=com.xm.rag.embedding.domain",
            "spring.json.value.default.type=com.xm.rag.embedding.domain.ChunkEmbeddedEvent"
        }
    )
    public void onChunkEmbedded(ChunkEmbeddedEvent event) {
        log.info("收到向量化完成事件 tenantId={} kbId={} documentId={} embedTaskId={} indexTaskId={} chunkCount={}",
            event.getTenantId(),
            event.getKbId(),
            event.getDocumentId(),
            event.getEmbedTaskId(),
            event.getIndexTaskId(),
            event.getEmbeddings() == null ? 0 : event.getEmbeddings().size()
        );
        applicationService.processChunkEmbeddedEvent(event);
    }
}

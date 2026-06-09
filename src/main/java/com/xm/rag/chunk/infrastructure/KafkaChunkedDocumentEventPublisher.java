package com.xm.rag.chunk.infrastructure;

import com.xm.rag.chunk.application.ChunkProperties;
import com.xm.rag.chunk.domain.ChunkedDocumentEvent;
import com.xm.rag.chunk.port.ChunkedDocumentEventPublisher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Kafka 切块完成事件发布器。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "rag.chunk", name = "enabled", havingValue = "true", matchIfMissing = true)
public class KafkaChunkedDocumentEventPublisher implements ChunkedDocumentEventPublisher {

    private final KafkaTemplate<String, ChunkedDocumentEvent> kafkaTemplate;
    private final ChunkProperties chunkProperties;

    /**
     * 构造发布器。
     *
     * @param kafkaTemplate Kafka 模板
     * @param chunkProperties 切块配置
     */
    public KafkaChunkedDocumentEventPublisher(KafkaTemplate<String, ChunkedDocumentEvent> kafkaTemplate,
                                              ChunkProperties chunkProperties) {
        this.kafkaTemplate = kafkaTemplate;
        this.chunkProperties = chunkProperties;
    }

    @Override
    public void publish(ChunkedDocumentEvent event) {
        log.info(
            "准备发布切块完成事件 topic={} tenantId={} documentId={} chunkTaskId={} embedTaskId={} chunkCount={}",
            chunkProperties.getChunkedDocumentTopic(),
            event.getTenantId(),
            event.getDocumentId(),
            event.getChunkTaskId(),
            event.getEmbedTaskId(),
            event.getChunkCount()
        );
        kafkaTemplate.send(chunkProperties.getChunkedDocumentTopic(), event.getDocumentId(), event);
    }
}

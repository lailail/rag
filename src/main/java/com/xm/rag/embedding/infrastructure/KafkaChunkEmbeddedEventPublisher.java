package com.xm.rag.embedding.infrastructure;

import com.xm.rag.embedding.application.EmbeddingProperties;
import com.xm.rag.embedding.domain.ChunkEmbeddedEvent;
import com.xm.rag.embedding.port.ChunkEmbeddedEventPublisher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Kafka 向量化完成事件发布器。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "rag.embedding", name = "enabled", havingValue = "true", matchIfMissing = true)
public class KafkaChunkEmbeddedEventPublisher implements ChunkEmbeddedEventPublisher {

    private final KafkaTemplate<String, ChunkEmbeddedEvent> kafkaTemplate;
    private final EmbeddingProperties properties;

    /**
     * 构造发布器。
     *
     * @param kafkaTemplate Kafka 模板
     * @param properties 向量化配置
     */
    public KafkaChunkEmbeddedEventPublisher(KafkaTemplate<String, ChunkEmbeddedEvent> kafkaTemplate,
                                            EmbeddingProperties properties) {
        this.kafkaTemplate = kafkaTemplate;
        this.properties = properties;
    }

    @Override
    public void publish(ChunkEmbeddedEvent event) {
        log.info("准备发布向量化完成事件 topic={} tenantId={} documentId={} embedTaskId={} indexTaskId={} chunkCount={}",
            properties.getChunkEmbeddedTopic(),
            event.getTenantId(),
            event.getDocumentId(),
            event.getEmbedTaskId(),
            event.getIndexTaskId(),
            event.getEmbeddings() != null ? event.getEmbeddings().size() : 0
        );
        kafkaTemplate.send(properties.getChunkEmbeddedTopic(), event.getDocumentId(), event);
    }
}

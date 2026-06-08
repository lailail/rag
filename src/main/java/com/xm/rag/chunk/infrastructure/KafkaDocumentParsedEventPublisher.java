package com.xm.rag.chunk.infrastructure;

import com.xm.rag.chunk.application.ChunkProperties;
import com.xm.rag.chunk.domain.DocumentParsedEvent;
import com.xm.rag.chunk.port.DocumentParsedEventPublisher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Kafka 文档解析完成事件发布器。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "rag.chunk", name = "enabled", havingValue = "true", matchIfMissing = true)
public class KafkaDocumentParsedEventPublisher implements DocumentParsedEventPublisher {

    private final KafkaTemplate<String, DocumentParsedEvent> kafkaTemplate;
    private final ChunkProperties chunkProperties;

    /**
     * 构造发布器。
     *
     * @param kafkaTemplate Kafka 模板
     * @param chunkProperties 切块配置
     */
    public KafkaDocumentParsedEventPublisher(KafkaTemplate<String, DocumentParsedEvent> kafkaTemplate,
                                             ChunkProperties chunkProperties) {
        this.kafkaTemplate = kafkaTemplate;
        this.chunkProperties = chunkProperties;
    }

    @Override
    public void publish(DocumentParsedEvent event) {
        log.info(
            "准备发布文档解析完成事件 topic={} tenantId={} documentId={} chunkTaskId={}",
            chunkProperties.getDocumentParsedTopic(),
            event.getTenantId(),
            event.getDocumentId(),
            event.getChunkTaskId()
        );
        kafkaTemplate.send(chunkProperties.getDocumentParsedTopic(), event.getDocumentId(), event);
    }
}

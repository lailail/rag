package com.xm.rag.upload.infrastructure;

import com.xm.rag.upload.application.UploadProperties;
import com.xm.rag.upload.domain.UploadCompletedEvent;
import com.xm.rag.upload.port.UploadEventPublisher;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Kafka 上传事件发布器。
 */
@Component
@ConditionalOnProperty(prefix = "rag.upload", name = "enabled", havingValue = "true", matchIfMissing = true)
public class KafkaUploadEventPublisher implements UploadEventPublisher {

    private final KafkaTemplate<String, UploadCompletedEvent> kafkaTemplate;
    private final UploadProperties uploadProperties;

    /**
     * 构造发布器。
     *
     * @param kafkaTemplate Kafka 模板
     * @param uploadProperties 上传配置
     */
    public KafkaUploadEventPublisher(KafkaTemplate<String, UploadCompletedEvent> kafkaTemplate,
                                     UploadProperties uploadProperties) {
        this.kafkaTemplate = kafkaTemplate;
        this.uploadProperties = uploadProperties;
    }

    @Override
    public void publish(UploadCompletedEvent event) {
        kafkaTemplate.send(uploadProperties.uploadCompletedTopic(), event.uploadSessionId(), event);
    }
}

package com.xm.rag.index.application;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 索引链路配置。
 */
@Data
@ConfigurationProperties(prefix = "rag.index")
public class IndexProperties {

    /**
     * 是否启用索引写入链路。
     */
    private boolean enabled = true;

    /**
     * 切块向量写入完成事件主题。
     */
    private String chunkEmbeddedTopic = "rag.document.embedded";

    /**
     * 索引消费者组。
     */
    private String consumerGroup = "rag-index-worker";

    /**
     * Elasticsearch 中的切块索引名称。
     */
    private String chunkIndexName = "rag-chunk-index";

    /**
     * 当前索引结构版本号。
     */
    private String indexVersion = "index-v1";
}

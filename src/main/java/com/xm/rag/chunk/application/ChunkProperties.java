package com.xm.rag.chunk.application;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 切块链路配置。
 */
@Data
@ConfigurationProperties(prefix = "rag.chunk")
public class ChunkProperties {

    /**
     * 是否启用切块 worker 骨架。
     */
    private boolean enabled = true;

    /**
     * 文档解析完成事件 topic。
     */
    private String documentParsedTopic = "rag.document.parsed";

    /**
     * 切块消费组。
     */
    private String consumerGroup = "rag-chunk-worker";
}

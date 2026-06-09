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
     * 切块完成事件 topic。
     */
    private String chunkedDocumentTopic = "rag.document.chunked";

    /**
     * 切块消费组。
     */
    private String consumerGroup = "rag-chunk-worker";

    /**
     * 父块最大字符数。
     */
    private int parentChunkMaxCharacters = 1500;

    /**
     * 子块最大字符数。
     */
    private int childChunkMaxCharacters = 500;

    /**
     * 子块重叠字符数。
     */
    private int childChunkOverlapCharacters = 100;

    /**
     * 切块策略版本号。
     */
    private String strategyVersion = "chunk-v1";
}

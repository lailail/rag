package com.xm.rag.embedding.application;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 向量化链路配置。
 */
@Data
@ConfigurationProperties(prefix = "rag.embedding")
public class EmbeddingProperties {

    /**
     * 是否启用向量化链路。
     */
    private boolean enabled = true;

    /**
     * 向量化 provider 名称。
     */
    private String provider = "dashscope";

    /**
     * 向量化模型名称。
     */
    private String model = "text-embedding-v4";

    /**
     * OpenAI 兼容接口基础地址。
     */
    private String baseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1";

    /**
     * 访问 API 所需的密钥。
     */
    private String apiKey;

    /**
     * 向量维度。
     */
    private int dimensions = 1024;

    /**
     * 批处理大小。
     */
    private int batchSize = 10;

    /**
     * 请求超时时间，单位秒。
     */
    private int timeoutSeconds = 30;

    /**
     * provider 内部最大重试次数。
     */
    private int maxRetryCount = 2;

    /**
     * provider 重试退避毫秒数。
     */
    private long retryBackoffMillis = 500;

    /**
     * embedding 版本号。
     */
    private String embeddingVersion = "embedding-v1";

    /**
     * 切块完成事件 topic。
     */
    private String chunkedDocumentTopic = "rag.document.chunked";

    /**
     * 向量化完成事件 topic。
     */
    private String chunkEmbeddedTopic = "rag.document.embedded";

    /**
     * 向量化消费者组。
     */
    private String consumerGroup = "rag-embedding-worker";
}

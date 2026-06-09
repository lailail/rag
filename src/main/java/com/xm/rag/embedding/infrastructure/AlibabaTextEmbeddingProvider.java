package com.xm.rag.embedding.infrastructure;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.xm.rag.embedding.application.EmbeddingProperties;
import com.xm.rag.embedding.application.EmbeddingRequest;
import com.xm.rag.embedding.port.EmbeddingProvider;
import java.time.Duration;
import java.util.List;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 阿里百炼 text-embedding-v4 Provider。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "rag.embedding", name = "enabled", havingValue = "true", matchIfMissing = true)
public class AlibabaTextEmbeddingProvider implements EmbeddingProvider {

    private final EmbeddingProperties properties;
    private final RestClient restClient;

    /**
     * 构造 Provider。
     *
     * @param properties 向量化配置
     */
    public AlibabaTextEmbeddingProvider(EmbeddingProperties properties) {
        this.properties = properties;

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(properties.getTimeoutSeconds()));
        requestFactory.setReadTimeout(Duration.ofSeconds(properties.getTimeoutSeconds()));

        this.restClient = RestClient.builder()
            .requestFactory(requestFactory)
            .baseUrl(properties.getBaseUrl())
            .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
            .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getApiKey())
            .build();
    }

    @Override
    public List<List<Double>> embedDocuments(EmbeddingRequest request) {
        if (request.getTexts() == null || request.getTexts().isEmpty()) {
            throw new IllegalArgumentException("待向量化文本不能为空");
        }
        if (properties.getApiKey() == null || properties.getApiKey().isBlank()) {
            throw new IllegalStateException("未配置阿里百炼 API Key");
        }

        DashScopeEmbeddingRequest payload = new DashScopeEmbeddingRequest();
        payload.setModel(request.getModel());
        payload.setInput(request.getTexts());
        payload.setDimensions(request.getDimensions());
        payload.setEncodingFormat("float");

        Exception lastException = null;
        for (int attempt = 1; attempt <= properties.getMaxRetryCount() + 1; attempt++) {
            try {
                DashScopeEmbeddingResponse response = restClient.post()
                    .uri("/embeddings")
                    .body(payload)
                    .retrieve()
                    .body(DashScopeEmbeddingResponse.class);
                if (response == null || response.getData() == null || response.getData().isEmpty()) {
                    throw new IllegalStateException("百炼向量接口返回空结果");
                }
                return response.getData().stream()
                    .map(DashScopeEmbeddingItem::getEmbedding)
                    .toList();
            } catch (Exception exception) {
                lastException = exception;
                log.warn("调用阿里百炼向量接口失败 provider={} model={} attempt={} batchSize={} reason={}",
                    properties.getProvider(),
                    request.getModel(),
                    attempt,
                    request.getTexts().size(),
                    exception.getMessage()
                );
                if (attempt <= properties.getMaxRetryCount()) {
                    try {
                        Thread.sleep(properties.getRetryBackoffMillis());
                    } catch (InterruptedException interruptedException) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException("向量接口重试等待被中断", interruptedException);
                    }
                }
            }
        }
        throw new IllegalStateException("调用阿里百炼向量接口失败", lastException);
    }

    /**
     * 百炼兼容接口请求体。
     */
    @Data
    private static class DashScopeEmbeddingRequest {

        /**
         * 模型名称。
         */
        private String model;

        /**
         * 输入文本列表。
         */
        private List<String> input;

        /**
         * 向量维度。
         */
        private Integer dimensions;

        /**
         * 向量编码格式。
         */
        @JsonProperty("encoding_format")
        private String encodingFormat;
    }

    /**
     * 百炼兼容接口响应体。
     */
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class DashScopeEmbeddingResponse {

        /**
         * 向量结果列表。
         */
        private List<DashScopeEmbeddingItem> data;
    }

    /**
     * 单条向量结果。
     */
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class DashScopeEmbeddingItem {

        /**
         * 向量值。
         */
        private List<Double> embedding;
    }
}

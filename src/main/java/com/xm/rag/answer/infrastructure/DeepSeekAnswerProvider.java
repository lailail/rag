package com.xm.rag.answer.infrastructure;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.xm.rag.answer.application.AnswerProperties;
import com.xm.rag.answer.application.AnswerProviderRequest;
import com.xm.rag.answer.application.AnswerProviderResult;
import com.xm.rag.answer.port.AnswerProvider;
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
 * DeepSeek 问答 Provider。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "rag.answer", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DeepSeekAnswerProvider implements AnswerProvider {

    private final AnswerProperties properties;
    private final RestClient restClient;

    /**
     * 构造 DeepSeek Provider。
     *
     * @param properties 问答配置
     */
    public DeepSeekAnswerProvider(AnswerProperties properties) {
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

    /**
     * 调用 DeepSeek 模型生成答案。
     *
     * @param request 模型调用请求
     * @return 模型调用结果
     */
    @Override
    public AnswerProviderResult generate(AnswerProviderRequest request) {
        if (properties.getApiKey() == null || properties.getApiKey().isBlank()) {
            throw new IllegalStateException("未配置 DeepSeek API Key");
        }
        if (request.getPrompt() == null || request.getPrompt().isBlank()) {
            throw new IllegalArgumentException("问答 Prompt 不能为空");
        }

        DeepSeekChatRequest payload = new DeepSeekChatRequest();
        payload.setModel(request.getModel());
        payload.setTemperature(properties.getTemperature());
        payload.setMaxTokens(properties.getMaxTokens());
        payload.setStream(false);
        payload.setMessages(List.of(new DeepSeekMessage("user", request.getPrompt())));

        Exception lastException = null;
        for (int attempt = 1; attempt <= properties.getMaxRetryCount() + 1; attempt++) {
            try {
                DeepSeekChatResponse response = restClient.post()
                    .uri("/chat/completions")
                    .body(payload)
                    .retrieve()
                    .body(DeepSeekChatResponse.class);
                if (response == null || response.getChoices() == null || response.getChoices().isEmpty()) {
                    throw new IllegalStateException("DeepSeek 返回空结果");
                }
                DeepSeekChoice choice = response.getChoices().get(0);
                if (choice.getMessage() == null || choice.getMessage().getContent() == null
                    || choice.getMessage().getContent().isBlank()) {
                    throw new IllegalStateException("DeepSeek 返回空答案");
                }
                return new AnswerProviderResult(
                    sanitizeText(choice.getMessage().getContent()),
                    providerName(),
                    request.getModel()
                );
            } catch (Exception exception) {
                lastException = exception;
                log.warn("调用 DeepSeek 问答接口失败 tenantId={} kbId={} sessionId={} queryId={} provider={} model={} attempt={} reason={}",
                    request.getTenantId(),
                    request.getKbId(),
                    request.getSessionId(),
                    request.getQueryId(),
                    providerName(),
                    request.getModel(),
                    attempt,
                    exception.getMessage()
                );
                if (attempt <= properties.getMaxRetryCount()) {
                    try {
                        Thread.sleep(properties.getRetryBackoffMillis());
                    } catch (InterruptedException interruptedException) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException("DeepSeek 重试等待被中断", interruptedException);
                    }
                }
            }
        }
        throw new IllegalStateException("调用 DeepSeek 问答接口失败", lastException);
    }

    /**
     * 返回当前问答模型提供方名称。
     *
     * @return 提供方名称
     */
    @Override
    public String providerName() {
        return "deepseek";
    }

    /**
     * 清洗文本空白字符。
     *
     * @param text 原始文本
     * @return 清洗后的文本
     */
    private String sanitizeText(String text) {
        if (text == null) {
            return "";
        }
        return text.replaceAll("\\s+", " ").trim();
    }

    /**
     * DeepSeek 请求体。
     */
    @Data
    private static class DeepSeekChatRequest {

        /**
         * 模型名称。
         */
        private String model;

        /**
         * 消息列表。
         */
        private List<DeepSeekMessage> messages;

        /**
         * 温度参数。
         */
        private double temperature;

        /**
         * 最大输出 token 数。
         */
        @JsonProperty("max_tokens")
        private int maxTokens;

        /**
         * 是否启用流式输出。
         */
        private boolean stream;
    }

    /**
     * DeepSeek 消息体。
     */
    @Data
    private static class DeepSeekMessage {

        /**
         * 消息角色。
         */
        private final String role;

        /**
         * 消息内容。
         */
        private final String content;
    }

    /**
     * DeepSeek 响应体。
     */
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class DeepSeekChatResponse {

        /**
         * 模型返回选项列表。
         */
        private List<DeepSeekChoice> choices;
    }

    /**
     * DeepSeek 单条返回项。
     */
    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class DeepSeekChoice {

        /**
         * 单条消息内容。
         */
        private DeepSeekMessage message;
    }
}

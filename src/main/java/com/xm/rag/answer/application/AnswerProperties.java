package com.xm.rag.answer.application;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 问答链路配置。
 */
@Data
@ConfigurationProperties(prefix = "rag.answer")
public class AnswerProperties {

    /**
     * 是否启用问答链路。
     */
    private boolean enabled = true;

    /**
     * 问答提供方标识。
     */
    private String provider = "deepseek";

    /**
     * 默认问答模型名称。
     */
    private String model = "deepseek-chat";

    /**
     * 提供方基础地址。
     */
    private String baseUrl = "https://api.deepseek.com";

    /**
     * 提供方访问密钥。
     */
    private String apiKey = "";

    /**
     * 默认采样温度。
     */
    private double temperature = 0.2D;

    /**
     * 单次回答允许输出的最大 token 数。
     */
    private int maxTokens = 2048;

    /**
     * 单次模型调用超时时间，单位秒。
     */
    private int timeoutSeconds = 60;

    /**
     * 模型调用最大重试次数。
     */
    private int maxRetryCount = 2;

    /**
     * 模型调用重试退避时间，单位毫秒。
     */
    private long retryBackoffMillis = 500L;

    /**
     * 答案 prompt 版本号。
     */
    private String answerPromptVersion = "answer-v1";

    /**
     * 引用 prompt 版本号。
     */
    private String citationPromptVersion = "citation-v1";

    /**
     * 无答案时的默认回复文案。
     */
    private String noAnswerText = "当前提供的资料中未找到足够依据，请补充更多资料后再试。";
}

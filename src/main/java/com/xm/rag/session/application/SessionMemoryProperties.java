package com.xm.rag.session.application;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 会话与记忆链路配置。
 */
@Data
@ConfigurationProperties(prefix = "rag.session")
public class SessionMemoryProperties {

    /**
     * 是否启用会话与记忆编排。
     */
    private boolean enabled = true;

    /**
     * 会话编排提供方标识。
     */
    private String provider = "agentscope-java";

    /**
     * 默认保留的最近消息条数。
     */
    private int recentMessageLimit = 5;

    /**
     * 触发摘要更新的消息条数阈值。
     */
    private int summaryTriggerMessageCount = 6;

    /**
     * 会话摘要允许占用的最大 token 数。
     */
    private int summaryMaxTokens = 400;

    /**
     * 是否启用长期偏好装载。
     */
    private boolean longTermPreferenceEnabled = true;

    /**
     * 会话摘要 prompt 版本号。
     */
    private String sessionSummaryPromptVersion = "session-summary-v1";

    /**
     * 长期记忆抽取 prompt 版本号。
     */
    private String memoryExtractionPromptVersion = "memory-extraction-v1";
}

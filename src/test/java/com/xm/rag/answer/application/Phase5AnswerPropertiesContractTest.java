package com.xm.rag.answer.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.xm.rag.session.application.SessionMemoryProperties;
import org.junit.jupiter.api.Test;

/**
 * Phase 5 问答与会话配置契约测试。
 */
class Phase5AnswerPropertiesContractTest {

    /**
     * 验证问答配置默认值满足 Phase 5 第一版要求。
     */
    @Test
    void shouldExposePhase5DefaultAnswerSettings() {
        AnswerProperties properties = new AnswerProperties();
        assertThat(properties.isEnabled()).isTrue();
        assertThat(properties.getProvider()).isEqualTo("deepseek");
        assertThat(properties.getModel()).isEqualTo("deepseek-chat");
        assertThat(properties.getTemperature()).isEqualTo(0.2D);
        assertThat(properties.getMaxTokens()).isEqualTo(2048);
        assertThat(properties.getTimeoutSeconds()).isEqualTo(60);
        assertThat(properties.getMaxRetryCount()).isEqualTo(2);
        assertThat(properties.getRetryBackoffMillis()).isEqualTo(500L);
        assertThat(properties.getAnswerPromptVersion()).isEqualTo("answer-v1");
        assertThat(properties.getCitationPromptVersion()).isEqualTo("citation-v1");
        assertThat(properties.getNoAnswerText()).isEqualTo("当前提供的资料中未找到足够依据，请补充更多资料后再试。");
    }

    /**
     * 验证会话配置默认值满足 Phase 5 第一版要求。
     */
    @Test
    void shouldExposePhase5DefaultSessionSettings() {
        SessionMemoryProperties properties = new SessionMemoryProperties();
        assertThat(properties.isEnabled()).isTrue();
        assertThat(properties.getProvider()).isEqualTo("agentscope-java");
        assertThat(properties.getRecentMessageLimit()).isEqualTo(5);
        assertThat(properties.getSummaryTriggerMessageCount()).isEqualTo(6);
        assertThat(properties.getSummaryMaxTokens()).isEqualTo(400);
        assertThat(properties.isLongTermPreferenceEnabled()).isTrue();
        assertThat(properties.getSessionSummaryPromptVersion()).isEqualTo("session-summary-v1");
        assertThat(properties.getMemoryExtractionPromptVersion()).isEqualTo("memory-extraction-v1");
    }
}

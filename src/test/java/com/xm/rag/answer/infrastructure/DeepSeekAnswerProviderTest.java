package com.xm.rag.answer.infrastructure;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.xm.rag.answer.application.AnswerProperties;
import com.xm.rag.answer.application.AnswerProviderRequest;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * DeepSeek Provider 测试。
 */
class DeepSeekAnswerProviderTest {

    /**
     * 验证未配置 API Key 时会拒绝调用远端模型。
     */
    @Test
    void shouldRejectWhenApiKeyIsMissing() {
        AnswerProperties properties = new AnswerProperties();
        properties.setApiKey("");
        DeepSeekAnswerProvider provider = new DeepSeekAnswerProvider(properties);

        assertThatThrownBy(() -> provider.generate(new AnswerProviderRequest(
            "query-1",
            "tenant-a",
            "kb-a",
            "session-1",
            "prompt",
            "deepseek-chat",
            "answer-v1"
        ))).isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("API Key");
    }
}

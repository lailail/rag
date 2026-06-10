package com.xm.rag.answer.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.xm.rag.answer.port.AnswerProvider;
import com.xm.rag.answer.port.PromptTemplateProvider;
import com.xm.rag.retrieval.application.CompressedDocumentContext;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 问答失败回退测试。
 */
class AnswerFallbackBehaviorTest {

    /**
     * 验证模型调用失败时会回退到配置化无答案文案。
     */
    @Test
    void shouldFallbackToNoAnswerWhenProviderThrowsException() {
        PromptTemplateProvider promptTemplateProvider = mock(PromptTemplateProvider.class);
        AnswerProvider answerProvider = mock(AnswerProvider.class);
        AnswerProperties properties = new AnswerProperties();
        properties.setNoAnswerText("当前提供的资料中未找到足够依据。");

        when(promptTemplateProvider.renderAnswerPrompt(any(AnswerPromptCommand.class))).thenReturn("prompt");
        when(answerProvider.providerName()).thenReturn("deepseek");
        when(answerProvider.generate(any(AnswerProviderRequest.class))).thenThrow(new IllegalStateException("gateway timeout"));

        AnswerApplicationService service = new AnswerApplicationService(promptTemplateProvider, answerProvider, properties);

        AnswerResult result = service.answer(new AnswerCommand(
            "query-1",
            "tenant-a",
            "kb-a",
            "session-1",
            "制度A是什么",
            List.of(),
            "",
            List.of(),
            List.of(new CompressedDocumentContext(
                "doc-1",
                "tenant-a",
                "kb-a",
                List.of("chunk-1"),
                List.of("第一章"),
                "制度A说明.pdf",
                List.of("vector"),
                "制度A要求先登记再审批。",
                20,
                0.8D
            ))
        ));

        assertThat(result.isNoAnswer()).isTrue();
        assertThat(result.isFallbackUsed()).isTrue();
        assertThat(result.getProvider()).isEqualTo("deepseek");
        assertThat(result.getAnswerText()).isEqualTo("当前提供的资料中未找到足够依据。");
    }
}

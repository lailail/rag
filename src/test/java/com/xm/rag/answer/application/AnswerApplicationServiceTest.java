package com.xm.rag.answer.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xm.rag.answer.port.AnswerProvider;
import com.xm.rag.answer.port.PromptTemplateProvider;
import com.xm.rag.retrieval.application.CompressedDocumentContext;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 问答应用服务测试。
 */
class AnswerApplicationServiceTest {

    /**
     * 验证问答服务会装载 Prompt 并调用 Provider 生成答案。
     */
    @Test
    void shouldGenerateAnswerByPromptAndProvider() {
        PromptTemplateProvider promptTemplateProvider = mock(PromptTemplateProvider.class);
        AnswerProvider answerProvider = mock(AnswerProvider.class);
        AnswerProperties properties = new AnswerProperties();
        properties.setModel("deepseek-chat");
        properties.setAnswerPromptVersion("answer-v1");
        properties.setCitationPromptVersion("citation-v1");

        when(promptTemplateProvider.renderAnswerPrompt(any(AnswerPromptCommand.class)))
            .thenReturn("rendered prompt");
        when(answerProvider.providerName()).thenReturn("deepseek");
        when(answerProvider.generate(any(AnswerProviderRequest.class)))
            .thenReturn(new AnswerProviderResult("基于资料的回答", "deepseek", "deepseek-chat"));

        AnswerApplicationService service = new AnswerApplicationService(
            promptTemplateProvider,
            answerProvider,
            properties
        );

        AnswerResult result = service.answer(new AnswerCommand(
            "query-1",
            "tenant-a",
            "kb-a",
            "session-1",
            "请解释制度A",
            List.of("上一轮问题", "上一轮回答"),
            "当前会话聚焦制度A",
            List.of("偏好简洁回答"),
            List.of(new CompressedDocumentContext(
                "doc-1",
                "tenant-a",
                "kb-a",
                List.of("chunk-1"),
                List.of("第一章"),
                List.of("vector"),
                "制度A要求先登记再审批",
                48,
                0.92D
            ))
        ));

        assertThat(result.getAnswerText()).isEqualTo("基于资料的回答");
        assertThat(result.isNoAnswer()).isFalse();
        assertThat(result.isFallbackUsed()).isFalse();
        assertThat(result.getProvider()).isEqualTo("deepseek");
        assertThat(result.getModel()).isEqualTo("deepseek-chat");
        assertThat(result.getAnswerPromptVersion()).isEqualTo("answer-v1");
        assertThat(result.getCitationPromptVersion()).isEqualTo("citation-v1");
        verify(promptTemplateProvider).renderAnswerPrompt(any(AnswerPromptCommand.class));
        verify(answerProvider).generate(any(AnswerProviderRequest.class));
    }

    /**
     * 验证无上下文时会直接返回配置化无答案结果，而不会调用模型。
     */
    @Test
    void shouldReturnConfiguredNoAnswerWhenContextIsEmpty() {
        PromptTemplateProvider promptTemplateProvider = mock(PromptTemplateProvider.class);
        AnswerProvider answerProvider = mock(AnswerProvider.class);
        AnswerProperties properties = new AnswerProperties();
        properties.setNoAnswerText("资料不足，暂时无法回答。");

        AnswerApplicationService service = new AnswerApplicationService(
            promptTemplateProvider,
            answerProvider,
            properties
        );

        AnswerResult result = service.answer(new AnswerCommand(
            "query-2",
            "tenant-a",
            "kb-a",
            "session-2",
            "请总结制度B",
            List.of(),
            "",
            List.of(),
            List.of()
        ));

        assertThat(result.getAnswerText()).isEqualTo("资料不足，暂时无法回答。");
        assertThat(result.isNoAnswer()).isTrue();
        assertThat(result.isFallbackUsed()).isTrue();
        assertThat(result.getProvider()).isEqualTo("no-answer-fallback");
        verify(promptTemplateProvider, never()).renderAnswerPrompt(any(AnswerPromptCommand.class));
        verify(answerProvider, never()).generate(any(AnswerProviderRequest.class));
    }
}

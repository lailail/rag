package com.xm.rag.answer.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.xm.rag.answer.application.AnswerPromptCommand;
import com.xm.rag.retrieval.application.CompressedDocumentContext;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Prompt 模板提供方测试。
 */
class RuleBasedPromptTemplateProviderTest {

    /**
     * 验证默认 Prompt 模板会包含问题、摘要、偏好和压缩上下文。
     */
    @Test
    void shouldRenderAnswerPromptWithQuestionSummaryPreferenceAndContext() {
        RuleBasedPromptTemplateProvider provider = new RuleBasedPromptTemplateProvider();

        String prompt = provider.renderAnswerPrompt(new AnswerPromptCommand(
            "query-1",
            "tenant-a",
            "kb-a",
            "session-1",
            "answer-v1",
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

        assertThat(prompt).contains("answer-v1");
        assertThat(prompt).contains("请解释制度A");
        assertThat(prompt).contains("当前会话聚焦制度A");
        assertThat(prompt).contains("偏好简洁回答");
        assertThat(prompt).contains("制度A要求先登记再审批");
        assertThat(prompt).contains("doc-1");
        assertThat(prompt).contains("第一章");
    }
}

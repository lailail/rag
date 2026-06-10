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
 * 问答引用映射测试。
 */
class AnswerCitationMappingTest {

    /**
     * 验证压缩上下文会被映射为文档级与块级引用结果。
     */
    @Test
    void shouldMapCompressedContextsToCitations() {
        PromptTemplateProvider promptTemplateProvider = mock(PromptTemplateProvider.class);
        AnswerProvider answerProvider = mock(AnswerProvider.class);
        AnswerProperties properties = new AnswerProperties();

        when(promptTemplateProvider.renderAnswerPrompt(any(AnswerPromptCommand.class))).thenReturn("prompt");
        when(answerProvider.providerName()).thenReturn("deepseek");
        when(answerProvider.generate(any(AnswerProviderRequest.class)))
            .thenReturn(new AnswerProviderResult("制度A的结论", "deepseek", "deepseek-chat"));

        AnswerApplicationService service = new AnswerApplicationService(promptTemplateProvider, answerProvider, properties);

        AnswerResult result = service.answer(new AnswerCommand(
            "query-1",
            "tenant-a",
            "kb-a",
            "session-1",
            "制度A是什么",
            List.of("上一轮问题"),
            "聚焦制度A",
            List.of("偏好简洁"),
            List.of(new CompressedDocumentContext(
                "doc-1",
                "tenant-a",
                "kb-a",
                List.of("chunk-1", "chunk-2"),
                List.of("第一章", "第一章/定义"),
                "制度A说明.pdf",
                List.of("vector", "rrf"),
                "制度A要求先登记再审批，然后由主管复核。",
                40,
                0.95D
            ))
        ));

        assertThat(result.getCitations()).hasSize(1);
        AnswerCitation citation = result.getCitations().get(0);
        assertThat(citation.getDocumentId()).isEqualTo("doc-1");
        assertThat(citation.getFileName()).isEqualTo("制度A说明.pdf");
        assertThat(citation.getChunkIds()).containsExactly("chunk-1", "chunk-2");
        assertThat(citation.getSectionPaths()).containsExactly("第一章", "第一章/定义");
        assertThat(citation.getSnippet()).contains("制度A要求先登记再审批");
    }
}

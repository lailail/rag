package com.xm.rag.answer.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Field;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/**
 * Phase 5 问答载荷契约测试。
 */
class Phase5AnswerPayloadContractTest {

    /**
     * 验证问答命令对象具备 Phase 5 第一版所需字段。
     */
    @Test
    void shouldExposeRequiredFieldsOnAnswerCommand() throws Exception {
        Class<?> type = Class.forName("com.xm.rag.answer.application.AnswerCommand");
        assertThat(fieldNamesOf(type)).contains(
            "queryId",
            "tenantId",
            "kbId",
            "sessionId",
            "question",
            "recentMessages",
            "conversationSummary",
            "longTermPreferences",
            "compressedContexts"
        );
    }

    /**
     * 验证答案返回对象具备正文、引用和元数据字段。
     */
    @Test
    void shouldExposeRequiredFieldsOnAnswerResult() throws Exception {
        Class<?> type = Class.forName("com.xm.rag.answer.application.AnswerResult");
        assertThat(fieldNamesOf(type)).contains(
            "queryId",
            "tenantId",
            "kbId",
            "sessionId",
            "answerText",
            "noAnswer",
            "fallbackUsed",
            "provider",
            "model",
            "answerPromptVersion",
            "citationPromptVersion",
            "citations"
        );
    }

    /**
     * 验证引用载荷对象具备文档级和块级引用字段。
     */
    @Test
    void shouldExposeRequiredFieldsOnAnswerCitation() throws Exception {
        Class<?> type = Class.forName("com.xm.rag.answer.application.AnswerCitation");
        assertThat(fieldNamesOf(type)).contains(
            "documentId",
            "fileName",
            "chunkIds",
            "sectionPaths",
            "snippet"
        );
    }

    /**
     * 提取字段名集合。
     *
     * @param type 目标类型
     * @return 字段名数组
     */
    private String[] fieldNamesOf(Class<?> type) {
        return Arrays.stream(type.getDeclaredFields())
            .map(Field::getName)
            .toArray(String[]::new);
    }
}

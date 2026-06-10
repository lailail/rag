package com.xm.rag.answer.application;

import com.xm.rag.retrieval.application.CompressedDocumentContext;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 问答 Prompt 渲染命令。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnswerPromptCommand {

    /**
     * 查询唯一标识。
     */
    private String queryId;

    /**
     * 租户标识。
     */
    private String tenantId;

    /**
     * 知识库标识。
     */
    private String kbId;

    /**
     * 会话标识。
     */
    private String sessionId;

    /**
     * 当前使用的答案 Prompt 版本。
     */
    private String answerPromptVersion;

    /**
     * 当前问题。
     */
    private String question;

    /**
     * 最近几轮消息文本。
     */
    private List<String> recentMessages;

    /**
     * 会话摘要。
     */
    private String conversationSummary;

    /**
     * 长期偏好列表。
     */
    private List<String> longTermPreferences;

    /**
     * 检索压缩后可供回答使用的文档上下文。
     */
    private List<CompressedDocumentContext> compressedContexts;
}

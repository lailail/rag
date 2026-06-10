package com.xm.rag.answer.application;

import com.xm.rag.retrieval.application.CompressedDocumentContext;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 问答生成命令对象。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnswerCommand {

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
     * 用户当前问题。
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
     * 长期偏好或长期记忆摘要。
     */
    private List<String> longTermPreferences;

    /**
     * 检索压缩后可直接供问答使用的上下文集合。
     */
    private List<CompressedDocumentContext> compressedContexts;
}

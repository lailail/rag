package com.xm.rag.retrieval.application;

import com.xm.rag.retrieval.domain.RetrievalFilter;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Query Rewrite 命令对象。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class QueryRewriteCommand {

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
     * 最近若干轮对话文本。
     */
    private List<String> recentMessages;

    /**
     * 会话摘要。
     */
    private String conversationSummary;

    /**
     * 调用方显式传入的过滤条件。
     */
    private RetrievalFilter explicitFilters;
}

package com.xm.rag.retrieval.application;

import com.xm.rag.retrieval.domain.RetrievalFilter;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 混合检索命令对象。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecallCommand {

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
     * 原始问题。
     */
    private String originalQuestion;

    /**
     * 改写后的检索查询。
     */
    private String searchQuery;

    /**
     * 结构化过滤条件。
     */
    private RetrievalFilter filters;
}

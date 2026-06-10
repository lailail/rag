package com.xm.rag.query.application;

import com.xm.rag.retrieval.domain.RetrievalFilter;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * RAG 统一查询命令。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RagQueryCommand {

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
     * 用户问题。
     */
    private String question;

    /**
     * 调用方显式过滤条件。
     */
    private RetrievalFilter explicitFilters;
}

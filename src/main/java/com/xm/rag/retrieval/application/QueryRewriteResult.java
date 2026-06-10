package com.xm.rag.retrieval.application;

import com.xm.rag.retrieval.domain.RetrievalFilter;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Query Rewrite 输出结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class QueryRewriteResult {

    /**
     * 本次检索实际使用的查询文本。
     */
    private String searchQuery;

    /**
     * 本次检索实际使用的结构化过滤条件。
     */
    private RetrievalFilter filters;

    /**
     * 是否发生了回退。
     */
    private boolean fallbackUsed;

    /**
     * 本次执行所使用的改写提供方标识。
     */
    private String provider;
}

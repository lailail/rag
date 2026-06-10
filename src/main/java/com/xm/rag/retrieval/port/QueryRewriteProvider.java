package com.xm.rag.retrieval.port;

import com.xm.rag.retrieval.application.QueryRewriteCommand;
import com.xm.rag.retrieval.application.QueryRewriteResult;

/**
 * Query Rewrite 提供方端口。
 */
public interface QueryRewriteProvider {

    /**
     * 执行检索问题改写。
     *
     * @param command 改写命令
     * @return 改写结果
     */
    QueryRewriteResult rewrite(QueryRewriteCommand command);

    /**
     * 返回当前提供方名称。
     *
     * @return 提供方名称
     */
    String providerName();
}

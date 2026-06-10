package com.xm.rag.retrieval.port;

import com.xm.rag.retrieval.application.RerankCommand;
import com.xm.rag.retrieval.domain.RetrievalCandidate;
import java.util.List;

/**
 * rerank Provider 端口。
 */
public interface RerankProvider {

    /**
     * 对候选列表执行重排。
     *
     * @param command rerank 命令
     * @param topK 返回条数
     * @return rerank 后的候选
     */
    List<RetrievalCandidate> rerank(RerankCommand command, int topK);

    /**
     * 返回 Provider 名称。
     *
     * @return Provider 名称
     */
    String providerName();
}

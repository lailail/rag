package com.xm.rag.embedding.port;

import com.xm.rag.embedding.application.EmbeddingRequest;
import java.util.List;

/**
 * 向量模型调用端口。
 */
public interface EmbeddingProvider {

    /**
     * 批量为文本生成向量。
     *
     * @param request 向量化请求
     * @return 与文本顺序一致的向量列表
     */
    List<List<Double>> embedDocuments(EmbeddingRequest request);
}

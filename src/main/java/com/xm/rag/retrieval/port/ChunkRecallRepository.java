package com.xm.rag.retrieval.port;

import com.xm.rag.retrieval.application.RecallCommand;
import com.xm.rag.retrieval.domain.RetrievalCandidate;
import java.util.List;

/**
 * 切块召回仓储端口。
 */
public interface ChunkRecallRepository {

    /**
     * 执行 lexical 召回。
     *
     * @param command 召回命令
     * @param topK 返回条数
     * @return 候选结果
     */
    List<RetrievalCandidate> lexicalRecall(RecallCommand command, int topK);

    /**
     * 执行 vector 召回。
     *
     * @param command 召回命令
     * @param queryVector 查询向量
     * @param topK 返回条数
     * @return 候选结果
     */
    List<RetrievalCandidate> vectorRecall(RecallCommand command, List<Double> queryVector, int topK);
}

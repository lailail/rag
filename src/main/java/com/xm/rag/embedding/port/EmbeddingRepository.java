package com.xm.rag.embedding.port;

import com.xm.rag.chunk.domain.ChunkDocument;
import com.xm.rag.embedding.application.EmbeddingTaskCommand;
import com.xm.rag.embedding.domain.ChunkEmbedding;
import java.time.Instant;
import java.util.List;

/**
 * 向量化持久化端口。
 */
public interface EmbeddingRepository {

    /**
     * 查询需要向量化的子块。
     *
     * @param documentId 文档标识
     * @param embedTaskId 向量化任务标识
     * @return 子块列表
     */
    List<ChunkDocument> findChildChunksForEmbedding(String documentId, String embedTaskId);

    /**
     * 标记向量化任务进入处理中。
     *
     * @param embedTaskId 向量化任务标识
     * @param now 当前时间
     */
    void markEmbedTaskRunning(String embedTaskId, Instant now);

    /**
     * 保存向量元数据并创建下游索引任务。
     *
     * @param command 向量化任务命令
     * @param embeddings 向量化结果
     * @param now 当前时间
     * @return 下游索引任务标识
     */
    String saveEmbeddingMetadataAndCreateIndexTask(EmbeddingTaskCommand command, List<ChunkEmbedding> embeddings, Instant now);

    /**
     * 标记向量化任务失败。
     *
     * @param embedTaskId 向量化任务标识
     * @param failureReason 失败原因
     * @param now 当前时间
     */
    void markEmbedTaskFailed(String embedTaskId, String failureReason, Instant now);
}

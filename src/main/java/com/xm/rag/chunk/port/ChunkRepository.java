package com.xm.rag.chunk.port;

import com.xm.rag.chunk.application.ChunkSourceDocument;
import com.xm.rag.chunk.application.ChunkTaskCommand;
import com.xm.rag.chunk.domain.ChunkDocument;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 切块持久化端口。
 */
public interface ChunkRepository {

    /**
     * 查询待切块的源文档内容。
     *
     * @param documentId 文档标识
     * @param chunkTaskId 切块任务标识
     * @return 待切块源文档
     */
    Optional<ChunkSourceDocument> findChunkSourceDocument(String documentId, String chunkTaskId);

    /**
     * 标记切块任务进入处理中。
     *
     * @param chunkTaskId 切块任务标识
     * @param now 当前时间
     */
    void markChunkTaskRunning(String chunkTaskId, Instant now);

    /**
     * 保存切块结果并创建下游 embedding 任务。
     *
     * @param command 切块任务命令
     * @param chunks 切块结果
     * @param now 当前时间
     * @return 下游 embedding 任务标识
     */
    String saveChunksAndCreateEmbedTask(ChunkTaskCommand command, List<ChunkDocument> chunks, Instant now);

    /**
     * 标记切块任务失败。
     *
     * @param chunkTaskId 切块任务标识
     * @param failureReason 失败原因
     * @param now 当前时间
     */
    void markChunkTaskFailed(String chunkTaskId, String failureReason, Instant now);
}

package com.xm.rag.index.port;

import com.xm.rag.index.application.ReindexCommand;
import com.xm.rag.index.domain.ReindexDocumentState;
import java.time.Instant;
import java.util.Optional;

/**
 * 单文档重建持久化端口。
 */
public interface DocumentReindexRepository {

    /**
     * 查询文档当前重建状态。
     *
     * @param documentId 文档标识
     * @return 文档重建状态
     */
    Optional<ReindexDocumentState> findDocumentState(String documentId);

    /**
     * 删除当前文档已有的切块与向量元数据。
     *
     * @param tenantId 租户标识
     * @param kbId 知识库标识
     * @param documentId 文档标识
     */
    void deleteExistingMetadata(String tenantId, String kbId, String documentId);

    /**
     * 为重建请求创建新的切块任务。
     *
     * @param command 重建命令
     * @param now 当前时间
     * @return 新切块任务标识
     */
    String createChunkTaskForReindex(ReindexCommand command, Instant now);
}

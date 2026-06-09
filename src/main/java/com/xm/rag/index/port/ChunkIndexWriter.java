package com.xm.rag.index.port;

import com.xm.rag.index.application.IndexTaskCommand;
import com.xm.rag.index.domain.ChunkIndexDocument;
import java.time.Instant;
import java.util.List;

/**
 * 切块索引写入端口。
 */
public interface ChunkIndexWriter {

    /**
     * 批量写入切块索引文档。
     *
     * @param command 索引任务命令
     * @param documents 待写入的切块索引文档
     * @param now 当前时间
     */
    void writeDocuments(IndexTaskCommand command, List<ChunkIndexDocument> documents, Instant now);
}

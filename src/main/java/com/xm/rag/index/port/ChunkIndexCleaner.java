package com.xm.rag.index.port;

/**
 * 切块索引清理端口。
 */
public interface ChunkIndexCleaner {

    /**
     * 删除指定文档在 Elasticsearch 中的历史索引文档。
     *
     * @param tenantId 租户标识
     * @param kbId 知识库标识
     * @param documentId 文档标识
     */
    void deleteDocumentIndex(String tenantId, String kbId, String documentId);
}

package com.xm.rag.upload.domain;

/**
 * 文档与索引任务 ID 对。
 *
 * @param documentId 文档 ID
 * @param indexTaskId 索引任务 ID
 */
public record DocumentIndexTaskIds(
    String documentId,
    String indexTaskId
) {
}

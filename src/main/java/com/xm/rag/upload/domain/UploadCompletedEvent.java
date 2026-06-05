package com.xm.rag.upload.domain;

/**
 * 上传完成事件。
 *
 * @param uploadSessionId 上传会话 ID
 * @param tenantId 租户 ID
 * @param kbId 知识库 ID
 * @param documentId 文档 ID
 * @param indexTaskId 索引任务 ID
 * @param bucket 桶名
 * @param finalObjectKey 最终对象键
 */
public record UploadCompletedEvent(
    String uploadSessionId,
    String tenantId,
    String kbId,
    String documentId,
    String indexTaskId,
    String bucket,
    String finalObjectKey
) {
}

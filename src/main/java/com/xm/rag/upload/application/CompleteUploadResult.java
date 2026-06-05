package com.xm.rag.upload.application;

/**
 * 完成上传返回结果。
 *
 * @param uploadSessionId 上传会话 ID
 * @param documentId 文档 ID
 * @param indexTaskId 索引任务 ID
 * @param finalObjectKey 最终对象键
 */
public record CompleteUploadResult(
    String uploadSessionId,
    String documentId,
    String indexTaskId,
    String finalObjectKey
) {
}

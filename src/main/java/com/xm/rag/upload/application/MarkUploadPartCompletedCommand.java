package com.xm.rag.upload.application;

/**
 * 标记分片上传完成命令。
 *
 * @param uploadSessionId 上传会话 ID
 * @param partNumber 分片号
 * @param etag 对象 ETag
 */
public record MarkUploadPartCompletedCommand(
    String uploadSessionId,
    int partNumber,
    String etag
) {
}

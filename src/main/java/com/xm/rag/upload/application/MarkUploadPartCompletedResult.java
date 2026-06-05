package com.xm.rag.upload.application;

/**
 * 标记分片完成返回结果。
 *
 * @param uploadSessionId 上传会话 ID
 * @param uploadedPartCount 已完成分片数量
 * @param partCount 总分片数
 * @param completed 是否全部完成
 */
public record MarkUploadPartCompletedResult(
    String uploadSessionId,
    long uploadedPartCount,
    int partCount,
    boolean completed
) {
}

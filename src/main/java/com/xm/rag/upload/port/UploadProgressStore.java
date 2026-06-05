package com.xm.rag.upload.port;

/**
 * 上传进度存储端口。
 */
public interface UploadProgressStore {

    /**
     * 初始化上传会话位图。
     *
     * @param uploadSessionId 会话 ID
     * @param partCount 分片数量
     */
    void initialize(String uploadSessionId, int partCount);

    /**
     * 标记某个分片已完成。
     *
     * @param uploadSessionId 会话 ID
     * @param partNumber 分片号
     * @param etag 分片 ETag
     */
    void markPartCompleted(String uploadSessionId, int partNumber, String etag);

    /**
     * 统计已上传分片数量。
     *
     * @param uploadSessionId 会话 ID
     * @param partCount 总分片数
     * @return 已上传数量
     */
    long countUploadedParts(String uploadSessionId, int partCount);
}

package com.xm.rag.upload.application;

/**
 * 初始化上传会话命令。
 *
 * @param tenantId 租户 ID
 * @param kbId 知识库 ID
 * @param fileName 文件名
 * @param contentType 内容类型
 * @param fileSize 文件大小
 * @param requestedPartSize 请求的分片大小
 */
public record InitUploadSessionCommand(
    String tenantId,
    String kbId,
    String fileName,
    String contentType,
    long fileSize,
    Long requestedPartSize
) {
}

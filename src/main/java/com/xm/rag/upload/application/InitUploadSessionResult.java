package com.xm.rag.upload.application;

import com.xm.rag.upload.domain.PartUploadDescriptor;
import java.time.Instant;
import java.util.List;

/**
 * 初始化上传会话返回结果。
 *
 * @param uploadSessionId 上传会话 ID
 * @param bucket 桶名
 * @param finalObjectKey 最终对象键
 * @param partSize 分片大小
 * @param partCount 分片数量
 * @param expiresAt 过期时间
 * @param parts 分片上传信息
 */
public record InitUploadSessionResult(
    String uploadSessionId,
    String bucket,
    String finalObjectKey,
    long partSize,
    int partCount,
    Instant expiresAt,
    List<PartUploadDescriptor> parts
) {
}

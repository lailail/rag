package com.xm.rag.upload.domain;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 上传会话领域对象。
 */
@Getter
@AllArgsConstructor
public class UploadSession {

    /**
     * 上传会话 ID。
     */
    private final String sessionId;

    /**
     * 租户 ID。
     */
    private final String tenantId;

    /**
     * 知识库 ID。
     */
    private final String kbId;

    /**
     * MinIO 桶名。
     */
    private final String bucket;

    /**
     * 原始文件名。
     */
    private final String fileName;

    /**
     * 文件内容类型。
     */
    private final String contentType;

    /**
     * 文件总大小。
     */
    private final long fileSize;

    /**
     * 单个分片大小。
     */
    private final long partSize;

    /**
     * 总分片数量。
     */
    private final int partCount;

    /**
     * 最终合并对象键。
     */
    private final String finalObjectKey;

    /**
     * 临时分片对象前缀。
     */
    private final String tempObjectPrefix;

    /**
     * 上传会话状态。
     */
    private final UploadSessionStatus status;

    /**
     * 会话过期时间。
     */
    private final Instant expiresAt;

    /**
     * 会话创建时间。
     */
    private final Instant createdAt;

    /**
     * 会话最后更新时间。
     */
    private final Instant updatedAt;

    /**
     * 创建新的上传会话。
     *
     * @param sessionId 会话 ID
     * @param tenantId 租户 ID
     * @param kbId 知识库 ID
     * @param bucket MinIO 桶名
     * @param fileName 文件名
     * @param contentType 内容类型
     * @param fileSize 文件大小
     * @param partSize 分片大小
     * @param partCount 分片数量
     * @param now 当前时间
     * @param sessionTtlMinutes 会话有效分钟数
     * @return 新会话
     */
    public static UploadSession newSession(String sessionId,
                                           String tenantId,
                                           String kbId,
                                           String bucket,
                                           String fileName,
                                           String contentType,
                                           long fileSize,
                                           long partSize,
                                           int partCount,
                                           Instant now,
                                           long sessionTtlMinutes) {
        String safeName = sanitizeFileName(fileName);
        String basePath = "uploads/" + tenantId + "/" + kbId + "/" + sessionId;
        return new UploadSession(
            sessionId,
            tenantId,
            kbId,
            bucket,
            fileName,
            contentType,
            fileSize,
            partSize,
            partCount,
            basePath + "/final/" + safeName,
            basePath + "/parts",
            UploadSessionStatus.INITIATED,
            now.plusSeconds(sessionTtlMinutes * 60),
            now,
            now
        );
    }

    /**
     * 返回指定分片对应的临时对象键。
     *
     * @param partNumber 分片号
     * @return 分片对象键
     */
    public String partObjectKey(int partNumber) {
        return tempObjectPrefix + "/part-" + partNumber;
    }

    /**
     * 标记会话进入上传中状态。
     *
     * @param now 当前时间
     * @return 新会话
     */
    public UploadSession markUploading(Instant now) {
        return new UploadSession(
            sessionId,
            tenantId,
            kbId,
            bucket,
            fileName,
            contentType,
            fileSize,
            partSize,
            partCount,
            finalObjectKey,
            tempObjectPrefix,
            UploadSessionStatus.UPLOADING,
            expiresAt,
            createdAt,
            now
        );
    }

    /**
     * 标记会话已完成对象合并和任务创建。
     *
     * @param now 当前时间
     * @return 新会话
     */
    public UploadSession markCompleted(Instant now) {
        return new UploadSession(
            sessionId,
            tenantId,
            kbId,
            bucket,
            fileName,
            contentType,
            fileSize,
            partSize,
            partCount,
            finalObjectKey,
            tempObjectPrefix,
            UploadSessionStatus.COMPLETED,
            expiresAt,
            createdAt,
            now
        );
    }

    /**
     * 标记会话已失败，通常用于过期上传清理后的兜底状态回写。
     *
     * @param now 当前时间
     * @return 新会话
     */
    public UploadSession markFailed(Instant now) {
        return new UploadSession(
            sessionId,
            tenantId,
            kbId,
            bucket,
            fileName,
            contentType,
            fileSize,
            partSize,
            partCount,
            finalObjectKey,
            tempObjectPrefix,
            UploadSessionStatus.FAILED,
            expiresAt,
            createdAt,
            now
        );
    }

    /**
     * 对文件名做基础清洗，避免对象键包含过多特殊字符。
     *
     * @param fileName 原始文件名
     * @return 清洗后的文件名
     */
    private static String sanitizeFileName(String fileName) {
        return fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}

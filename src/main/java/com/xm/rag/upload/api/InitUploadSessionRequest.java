package com.xm.rag.upload.api;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 初始化上传会话请求。
 *
 * @param tenantId 租户 ID
 * @param kbId 知识库 ID
 * @param fileName 文件名
 * @param contentType 内容类型
 * @param fileSize 文件大小
 * @param requestedPartSize 请求的分片大小
 */
public record InitUploadSessionRequest(
    @NotBlank String tenantId,
    @NotBlank String kbId,
    @NotBlank String fileName,
    @NotBlank String contentType,
    @NotNull @Min(1) Long fileSize,
    @Min(1) Long requestedPartSize
) {
}

package com.xm.rag.upload.api;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 初始化上传会话请求。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class InitUploadSessionRequest {

    /**
     * 租户 ID。
     */
    @NotBlank
    private String tenantId;

    /**
     * 知识库 ID。
     */
    @NotBlank
    private String kbId;

    /**
     * 文件名。
     */
    @NotBlank
    private String fileName;

    /**
     * 内容类型。
     */
    @NotBlank
    private String contentType;

    /**
     * 文件大小。
     */
    @NotNull
    @Min(1)
    private Long fileSize;

    /**
     * 请求的分片大小。
     */
    @Min(1)
    private Long requestedPartSize;
}

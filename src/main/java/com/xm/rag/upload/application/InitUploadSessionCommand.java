package com.xm.rag.upload.application;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 初始化上传会话命令。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class InitUploadSessionCommand {

    /**
     * 租户 ID。
     */
    private String tenantId;

    /**
     * 知识库 ID。
     */
    private String kbId;

    /**
     * 文件名。
     */
    private String fileName;

    /**
     * 内容类型。
     */
    private String contentType;

    /**
     * 文件大小。
     */
    private long fileSize;

    /**
     * 请求的分片大小。
     */
    private Long requestedPartSize;
}

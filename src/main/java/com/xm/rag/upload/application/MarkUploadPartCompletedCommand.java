package com.xm.rag.upload.application;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 标记分片上传完成命令。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MarkUploadPartCompletedCommand {

    /**
     * 上传会话 ID。
     */
    private String uploadSessionId;

    /**
     * 分片号。
     */
    private int partNumber;

    /**
     * 对象 ETag。
     */
    private String etag;
}

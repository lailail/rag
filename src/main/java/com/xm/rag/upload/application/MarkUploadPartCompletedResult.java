package com.xm.rag.upload.application;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 标记分片完成返回结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MarkUploadPartCompletedResult {

    /**
     * 上传会话 ID。
     */
    private String uploadSessionId;

    /**
     * 已完成分片数量。
     */
    private long uploadedPartCount;

    /**
     * 总分片数。
     */
    private int partCount;

    /**
     * 是否全部完成。
     */
    private boolean completed;
}

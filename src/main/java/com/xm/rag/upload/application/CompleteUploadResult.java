package com.xm.rag.upload.application;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 完成上传返回结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompleteUploadResult {

    /**
     * 上传会话 ID。
     */
    private String uploadSessionId;

    /**
     * 文档 ID。
     */
    private String documentId;

    /**
     * 索引任务 ID。
     */
    private String indexTaskId;

    /**
     * 最终对象键。
     */
    private String finalObjectKey;
}

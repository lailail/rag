package com.xm.rag.upload.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 上传完成事件。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UploadCompletedEvent {

    /**
     * 上传会话 ID。
     */
    private String uploadSessionId;

    /**
     * 租户 ID。
     */
    private String tenantId;

    /**
     * 知识库 ID。
     */
    private String kbId;

    /**
     * 文档 ID。
     */
    private String documentId;

    /**
     * 索引任务 ID。
     */
    private String indexTaskId;

    /**
     * 桶名。
     */
    private String bucket;

    /**
     * 最终对象键。
     */
    private String finalObjectKey;
}

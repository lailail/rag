package com.xm.rag.upload.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 文档与索引任务 ID 对。
 */
@Getter
@AllArgsConstructor
public class DocumentIndexTaskIds {

    /**
     * 文档 ID。
     */
    private final String documentId;

    /**
     * 索引任务 ID。
     */
    private final String indexTaskId;
}

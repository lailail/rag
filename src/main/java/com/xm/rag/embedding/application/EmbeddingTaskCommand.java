package com.xm.rag.embedding.application;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 向量化任务执行命令。
 */
@Data
@AllArgsConstructor
public class EmbeddingTaskCommand {

    /**
     * 租户标识。
     */
    private String tenantId;

    /**
     * 知识库标识。
     */
    private String kbId;

    /**
     * 文档标识。
     */
    private String documentId;

    /**
     * 向量化任务标识。
     */
    private String embedTaskId;
}

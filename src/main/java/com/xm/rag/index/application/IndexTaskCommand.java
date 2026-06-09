package com.xm.rag.index.application;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 索引任务命令对象。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class IndexTaskCommand {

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
     * 索引任务标识。
     */
    private String indexTaskId;
}

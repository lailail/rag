package com.xm.rag.index.application;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 单文档重建结果。
 */
@Data
@AllArgsConstructor
public class ReindexResult {

    /**
     * 文档标识。
     */
    private String documentId;

    /**
     * 新创建的切块任务标识。
     */
    private String chunkTaskId;

    /**
     * 本次重建是否为强制模式。
     */
    private boolean force;
}

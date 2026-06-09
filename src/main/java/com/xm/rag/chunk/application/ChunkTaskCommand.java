package com.xm.rag.chunk.application;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 切块任务执行命令。
 */
@Data
@AllArgsConstructor
public class ChunkTaskCommand {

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
     * 切块任务标识。
     */
    private String chunkTaskId;
}

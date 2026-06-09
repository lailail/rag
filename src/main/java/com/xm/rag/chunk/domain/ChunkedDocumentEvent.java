package com.xm.rag.chunk.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 文档切块完成后发往 embedding 链路的事件。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChunkedDocumentEvent {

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

    /**
     * 下游 embedding 任务标识。
     */
    private String embedTaskId;

    /**
     * 本次切块产生的总块数。
     */
    private int chunkCount;
}

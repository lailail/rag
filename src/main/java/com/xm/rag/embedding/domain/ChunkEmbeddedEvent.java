package com.xm.rag.embedding.domain;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 文档向量化完成后发往索引链路的事件。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChunkEmbeddedEvent {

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

    /**
     * 下游索引任务标识。
     */
    private String indexTaskId;

    /**
     * 本次向量化结果。
     */
    private List<ChunkEmbedding> embeddings;
}

package com.xm.rag.index.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 单文档重建前的文档状态快照。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReindexDocumentState {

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
     * 文档当前状态。
     */
    private String documentStatus;

    /**
     * 是否存在成功的解析结果。
     */
    private boolean parsed;

    /**
     * 当前最新切块策略版本。
     */
    private String currentChunkStrategyVersion;

    /**
     * 当前最新向量版本。
     */
    private String currentEmbeddingVersion;

    /**
     * 当前最新索引版本。
     */
    private String currentIndexVersion;
}

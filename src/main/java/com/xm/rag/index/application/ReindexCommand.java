package com.xm.rag.index.application;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 单文档重建命令。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReindexCommand {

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
     * 目标切块策略版本。
     */
    private String targetChunkStrategyVersion;

    /**
     * 目标向量版本。
     */
    private String targetEmbeddingVersion;

    /**
     * 目标索引版本。
     */
    private String targetIndexVersion;

    /**
     * 是否强制重建。
     */
    private boolean force;

    /**
     * 重建原因。
     */
    private String reason;
}

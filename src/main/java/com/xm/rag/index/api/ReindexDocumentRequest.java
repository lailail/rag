package com.xm.rag.index.api;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 单文档重建请求。
 */
@Data
public class ReindexDocumentRequest {

    /**
     * 租户标识。
     */
    @NotBlank
    private String tenantId;

    /**
     * 知识库标识。
     */
    @NotBlank
    private String kbId;

    /**
     * 文档标识。
     */
    @NotBlank
    private String documentId;

    /**
     * 目标切块策略版本。
     */
    @NotBlank
    private String targetChunkStrategyVersion;

    /**
     * 目标向量版本。
     */
    @NotBlank
    private String targetEmbeddingVersion;

    /**
     * 目标索引版本。
     */
    @NotBlank
    private String targetIndexVersion;

    /**
     * 是否强制重建。
     */
    private boolean force;

    /**
     * 重建原因。
     */
    @NotBlank
    private String reason;
}

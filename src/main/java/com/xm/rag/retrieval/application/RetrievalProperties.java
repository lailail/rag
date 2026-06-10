package com.xm.rag.retrieval.application;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 检索编排链路配置。
 */
@Data
@ConfigurationProperties(prefix = "rag.retrieval")
public class RetrievalProperties {

    /**
     * 是否启用检索编排链路。
     */
    private boolean enabled = true;

    /**
     * 是否启用 Query Rewrite。
     */
    private boolean rewriteEnabled = true;

    /**
     * 是否启用 lexical recall。
     */
    private boolean lexicalEnabled = true;

    /**
     * 是否启用 vector recall。
     */
    private boolean vectorEnabled = true;

    /**
     * 是否启用 rerank。
     */
    private boolean rerankEnabled = true;

    /**
     * 是否启用上下文压缩。
     */
    private boolean compressionEnabled = true;

    /**
     * lexical recall 默认召回数量。
     */
    private int lexicalTopK = 30;

    /**
     * vector recall 默认召回数量。
     */
    private int vectorTopK = 30;

    /**
     * RRF 融合常量 k。
     */
    private int rrfK = 60;

    /**
     * 融合后进入 rerank 的默认候选数量。
     */
    private int rerankCandidateTopK = 24;

    /**
     * rerank 后保留的默认候选数量。
     */
    private int rerankResultTopK = 10;

    /**
     * 单文档允许保留的最大候选块数量。
     */
    private int maxChunksPerDocument = 4;

    /**
     * 压缩后最多保留的文档数量。
     */
    private int compressedDocumentLimit = 4;

    /**
     * 最终上下文 token 预算。
     */
    private int contextTokenBudget = 2500;

    /**
     * 相邻块整形窗口大小。
     */
    private int adjacentChunkWindow = 1;
}

package com.xm.rag.retrieval.domain;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统一检索候选结果对象。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RetrievalCandidate {

    /**
     * 当前主命中的切块标识。
     */
    private String chunkId;

    /**
     * 当前候选关联的切块标识列表。
     */
    private List<String> chunkIds;

    /**
     * 文档标识。
     */
    private String documentId;

    /**
     * 租户标识。
     */
    private String tenantId;

    /**
     * 知识库标识。
     */
    private String kbId;

    /**
     * 父块标识。
     */
    private String parentChunkId;

    /**
     * 切块类型。
     */
    private String chunkType;

    /**
     * 切块顺序。
     */
    private Integer chunkOrder;

    /**
     * 结构路径。
     */
    private String sectionPath;

    /**
     * 候选正文内容。
     */
    private String contentText;

    /**
     * 正文长度。
     */
    private Integer contentLength;

    /**
     * 估算 token 数量。
     */
    private Integer tokenCount;

    /**
     * 候选来源标识列表，例如 lexical、vector、rrf。
     */
    private List<String> sources;

    /**
     * lexical recall 分数。
     */
    private Double lexicalScore;

    /**
     * vector recall 分数。
     */
    private Double vectorScore;

    /**
     * RRF 融合分数。
     */
    private Double rrfScore;

    /**
     * rerank 分数。
     */
    private Double rerankScore;

    /**
     * 切块策略版本。
     */
    private String chunkStrategyVersion;

    /**
     * 向量版本。
     */
    private String embeddingVersion;

    /**
     * 索引版本。
     */
    private String indexVersion;
}

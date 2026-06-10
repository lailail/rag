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
     * 候选所属文件名。
     */
    private String fileName;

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

    /**
     * 兼容旧构造参数顺序的候选对象构造方法。
     *
     * @param chunkId 当前主命中的切块标识
     * @param chunkIds 当前候选关联的切块标识列表
     * @param documentId 文档标识
     * @param tenantId 租户标识
     * @param kbId 知识库标识
     * @param parentChunkId 父块标识
     * @param chunkType 切块类型
     * @param chunkOrder 切块顺序
     * @param sectionPath 结构路径
     * @param contentText 候选正文内容
     * @param contentLength 正文长度
     * @param tokenCount 估算 token 数量
     * @param sources 候选来源标识列表
     * @param lexicalScore lexical recall 分数
     * @param vectorScore vector recall 分数
     * @param rrfScore RRF 融合分数
     * @param rerankScore rerank 分数
     * @param chunkStrategyVersion 切块策略版本
     * @param embeddingVersion 向量版本
     * @param indexVersion 索引版本
     */
    public RetrievalCandidate(String chunkId,
                              List<String> chunkIds,
                              String documentId,
                              String tenantId,
                              String kbId,
                              String parentChunkId,
                              String chunkType,
                              Integer chunkOrder,
                              String sectionPath,
                              String contentText,
                              Integer contentLength,
                              Integer tokenCount,
                              List<String> sources,
                              Double lexicalScore,
                              Double vectorScore,
                              Double rrfScore,
                              Double rerankScore,
                              String chunkStrategyVersion,
                              String embeddingVersion,
                              String indexVersion) {
        this(
            chunkId,
            chunkIds,
            documentId,
            tenantId,
            kbId,
            parentChunkId,
            chunkType,
            chunkOrder,
            sectionPath,
            "",
            contentText,
            contentLength,
            tokenCount,
            sources,
            lexicalScore,
            vectorScore,
            rrfScore,
            rerankScore,
            chunkStrategyVersion,
            embeddingVersion,
            indexVersion
        );
    }
}

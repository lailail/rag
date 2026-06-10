package com.xm.rag.retrieval.application;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 压缩后的文档级上下文载荷。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompressedDocumentContext {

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
     * 当前文档上下文关联的切块标识列表。
     */
    private List<String> chunkIds;

    /**
     * 当前文档上下文关联的章节路径列表。
     */
    private List<String> sectionPaths;

    /**
     * 当前文档上下文所属文件名。
     */
    private String fileName;

    /**
     * 当前文档上下文来源列表。
     */
    private List<String> sources;

    /**
     * 压缩后的上下文正文。
     */
    private String contentText;

    /**
     * 压缩后的估算 token 数量。
     */
    private Integer tokenCount;

    /**
     * 当前文档上下文的最高 rerank 分数。
     */
    private Double rerankScore;

    /**
     * 兼容旧构造参数顺序的压缩上下文构造方法。
     *
     * @param documentId 文档标识
     * @param tenantId 租户标识
     * @param kbId 知识库标识
     * @param chunkIds 当前文档上下文关联的切块标识列表
     * @param sectionPaths 当前文档上下文关联的章节路径列表
     * @param sources 当前文档上下文来源列表
     * @param contentText 压缩后的上下文正文
     * @param tokenCount 压缩后的估算 token 数量
     * @param rerankScore 当前文档上下文的最高 rerank 分数
     */
    public CompressedDocumentContext(String documentId,
                                     String tenantId,
                                     String kbId,
                                     List<String> chunkIds,
                                     List<String> sectionPaths,
                                     List<String> sources,
                                     String contentText,
                                     Integer tokenCount,
                                     Double rerankScore) {
        this(
            documentId,
            tenantId,
            kbId,
            chunkIds,
            sectionPaths,
            "",
            sources,
            contentText,
            tokenCount,
            rerankScore
        );
    }
}

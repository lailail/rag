package com.xm.rag.embedding.domain;

import com.xm.rag.chunk.domain.ChunkType;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 切块向量化结果。
 */
@Data
@AllArgsConstructor
public class ChunkEmbedding {

    /**
     * 切块标识。
     */
    private String chunkId;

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
     * 原始文件名，用于召回阶段的文件名过滤。
     */
    private String fileName;

    /**
     * 父块标识。
     */
    private String parentChunkId;

    /**
     * 切块类型。
     */
    private ChunkType chunkType;

    /**
     * 切块顺序。
     */
    private Integer chunkOrder;

    /**
     * 结构路径。
     */
    private String sectionPath;

    /**
     * 切块文本内容。
     */
    private String contentText;

    /**
     * 原切块策略版本号。
     */
    private String chunkStrategyVersion;

    /**
     * 使用的向量模型名称。
     */
    private String embeddingModel;

    /**
     * 向量版本号。
     */
    private String embeddingVersion;

    /**
     * 向量维度。
     */
    private Integer vectorDimension;

    /**
     * 实际向量值。
     */
    private List<Double> embedding;
}

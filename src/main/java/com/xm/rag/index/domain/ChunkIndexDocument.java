package com.xm.rag.index.domain;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 待写入 Elasticsearch 的切块索引文档。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChunkIndexDocument {

    /**
     * 切块标识，同时作为 ES 文档主键。
     */
    private String chunkId;

    /**
     * 文档标识。
     */
    private String documentId;

    /**
     * 原始文件名，用于文件名级召回过滤。
     */
    private String fileName;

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
     * 切块正文内容。
     */
    private String contentText;

    /**
     * 切块正文长度。
     */
    private Integer contentLength;

    /**
     * 向量值。
     */
    private List<Double> embedding;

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

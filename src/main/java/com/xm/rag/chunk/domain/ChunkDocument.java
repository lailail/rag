package com.xm.rag.chunk.domain;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 文档切块领域对象。
 */
@Data
@AllArgsConstructor
public class ChunkDocument {

    /**
     * 切块标识。
     */
    private String id;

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
     * 原始文件名，用于后续索引过滤。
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
     * 起始页码。
     */
    private Integer pageStart;

    /**
     * 结束页码。
     */
    private Integer pageEnd;

    /**
     * 切块正文。
     */
    private String contentText;

    /**
     * 文本长度。
     */
    private Integer contentLength;

    /**
     * token 数量。
     */
    private Integer tokenCount;

    /**
     * 切块策略版本。
     */
    private String chunkStrategyVersion;
}

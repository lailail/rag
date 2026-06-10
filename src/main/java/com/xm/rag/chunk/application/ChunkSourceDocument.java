package com.xm.rag.chunk.application;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 待切块的源文档内容。
 */
@Data
@AllArgsConstructor
public class ChunkSourceDocument {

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
     * 原始文件名，用于索引过滤与引用展示。
     */
    private String fileName;

    /**
     * 切块任务标识。
     */
    private String chunkTaskId;

    /**
     * 文档标题或文件名。
     */
    private String documentTitle;

    /**
     * 解析后的纯文本内容。
     */
    private String contentText;
}

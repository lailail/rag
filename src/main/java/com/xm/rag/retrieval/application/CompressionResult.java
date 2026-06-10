package com.xm.rag.retrieval.application;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 上下文压缩结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompressionResult {

    /**
     * 压缩后的文档级上下文列表。
     */
    private List<CompressedDocumentContext> documents;

    /**
     * 最终纳入上下文的总 token 数量。
     */
    private int totalTokenCount;

    /**
     * 本次是否走了回退逻辑。
     */
    private boolean fallbackUsed;
}

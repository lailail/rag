package com.xm.rag.ingestion.domain;

import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 文档解析结果。
 */
@Getter
@AllArgsConstructor
public class ParsedDocument {

    /**
     * 提取出的文本。
     */
    private final String text;

    /**
     * 文本长度。
     */
    private final int contentLength;

    /**
     * 解析器名称。
     */
    private final String parserName;

    /**
     * 是否启用了 OCR 上下文。
     */
    private final boolean ocrApplied;

    /**
     * Tika 元数据。
     */
    private final Map<String, String> metadata;
}

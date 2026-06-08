package com.xm.rag.ingestion.domain;

import java.util.Map;

/**
 * 文档解析结果。
 *
 * @param text 提取出的文本
 * @param contentLength 文本长度
 * @param parserName 解析器名称
 * @param ocrApplied 是否启用了 OCR 上下文
 * @param metadata Tika 元数据
 */
public record ParsedDocument(
    String text,
    int contentLength,
    String parserName,
    boolean ocrApplied,
    Map<String, String> metadata
) {
}

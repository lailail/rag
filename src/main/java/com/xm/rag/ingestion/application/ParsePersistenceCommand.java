package com.xm.rag.ingestion.application;

import com.xm.rag.ingestion.domain.DocumentForParsing;
import com.xm.rag.ingestion.domain.ParsedDocument;
import java.time.Instant;

/**
 * 解析结果持久化命令。
 *
 * @param indexTaskId 任务 ID
 * @param document 文档信息
 * @param parsedDocument 解析结果
 * @param now 当前时间
 */
public record ParsePersistenceCommand(
    String indexTaskId,
    DocumentForParsing document,
    ParsedDocument parsedDocument,
    Instant now
) {
}

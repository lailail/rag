package com.xm.rag.ingestion.application;

import com.xm.rag.ingestion.domain.DocumentForParsing;
import com.xm.rag.ingestion.domain.ParsedDocument;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 解析结果持久化命令。
 */
@Getter
@AllArgsConstructor
public class ParsePersistenceCommand {

    /**
     * 任务 ID。
     */
    private final String indexTaskId;

    /**
     * 文档信息。
     */
    private final DocumentForParsing document;

    /**
     * 解析结果。
     */
    private final ParsedDocument parsedDocument;

    /**
     * 当前时间。
     */
    private final Instant now;
}

package com.xm.rag.ingestion.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 待解析文档视图。
 */
@Getter
@AllArgsConstructor
public class DocumentForParsing {

    /**
     * 文档 ID。
     */
    private final String documentId;

    /**
     * 租户 ID。
     */
    private final String tenantId;

    /**
     * 知识库 ID。
     */
    private final String kbId;

    /**
     * 文件名。
     */
    private final String fileName;

    /**
     * MIME 类型。
     */
    private final String mimeType;

    /**
     * MinIO 桶。
     */
    private final String bucket;

    /**
     * MinIO 对象键。
     */
    private final String objectKey;
}

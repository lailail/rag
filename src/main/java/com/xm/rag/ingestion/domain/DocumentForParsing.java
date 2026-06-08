package com.xm.rag.ingestion.domain;

/**
 * 待解析文档视图。
 *
 * @param documentId 文档 ID
 * @param tenantId 租户 ID
 * @param kbId 知识库 ID
 * @param fileName 文件名
 * @param mimeType MIME 类型
 * @param bucket MinIO 桶
 * @param objectKey MinIO 对象键
 */
public record DocumentForParsing(
    String documentId,
    String tenantId,
    String kbId,
    String fileName,
    String mimeType,
    String bucket,
    String objectKey
) {
}

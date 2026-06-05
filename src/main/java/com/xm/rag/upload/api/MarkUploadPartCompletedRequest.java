package com.xm.rag.upload.api;

import jakarta.validation.constraints.NotBlank;

/**
 * 标记分片完成请求。
 *
 * @param etag 对象 ETag
 */
public record MarkUploadPartCompletedRequest(@NotBlank String etag) {
}

package com.xm.rag.upload.api;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 标记分片完成请求。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MarkUploadPartCompletedRequest {

    /**
     * 对象 ETag。
     */
    @NotBlank
    private String etag;
}

package com.xm.rag.upload.application;

import com.xm.rag.upload.domain.PartUploadDescriptor;
import java.time.Instant;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 初始化上传会话返回结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class InitUploadSessionResult {

    /**
     * 上传会话 ID。
     */
    private String uploadSessionId;

    /**
     * 桶名。
     */
    private String bucket;

    /**
     * 最终对象键。
     */
    private String finalObjectKey;

    /**
     * 分片大小。
     */
    private long partSize;

    /**
     * 分片数量。
     */
    private int partCount;

    /**
     * 过期时间。
     */
    private Instant expiresAt;

    /**
     * 分片上传信息。
     */
    private List<PartUploadDescriptor> parts;
}

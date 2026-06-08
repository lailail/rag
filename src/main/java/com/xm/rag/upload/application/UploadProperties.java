package com.xm.rag.upload.application;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 上传链路配置。
 */
@Data
@ConfigurationProperties(prefix = "rag.upload")
public class UploadProperties {

    /**
     * 是否启用上传链路。
     */
    private boolean enabled = true;

    /**
     * 默认分片大小，默认 5MB。
     */
    private long defaultPartSizeBytes = 5L * 1024 * 1024;

    /**
     * 最大允许分片数。
     */
    private int maxParts = 1000;

    /**
     * 上传会话过期分钟数。
     */
    private long sessionTtlMinutes = 120;

    /**
     * 默认上传桶。
     */
    private String bucket = "rag-docs";

    /**
     * 上传完成事件 topic。
     */
    private String uploadCompletedTopic = "rag.document.uploaded";

    /**
     * 是否启用过期上传会话清理任务。
     */
    private boolean cleanupEnabled = true;

    /**
     * 过期上传会话清理任务的批量大小。
     */
    private int cleanupBatchSize = 100;

    /**
     * 过期上传会话清理任务的执行间隔秒数。
     */
    private long cleanupFixedDelaySeconds = 300;
}

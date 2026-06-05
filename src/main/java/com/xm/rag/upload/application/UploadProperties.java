package com.xm.rag.upload.application;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 上传链路配置。
 */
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

    public boolean enabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public long defaultPartSizeBytes() {
        return defaultPartSizeBytes;
    }

    public void setDefaultPartSizeBytes(long defaultPartSizeBytes) {
        this.defaultPartSizeBytes = defaultPartSizeBytes;
    }

    public int maxParts() {
        return maxParts;
    }

    public void setMaxParts(int maxParts) {
        this.maxParts = maxParts;
    }

    public long sessionTtlMinutes() {
        return sessionTtlMinutes;
    }

    public void setSessionTtlMinutes(long sessionTtlMinutes) {
        this.sessionTtlMinutes = sessionTtlMinutes;
    }

    public String bucket() {
        return bucket;
    }

    public void setBucket(String bucket) {
        this.bucket = bucket;
    }

    public String uploadCompletedTopic() {
        return uploadCompletedTopic;
    }

    public void setUploadCompletedTopic(String uploadCompletedTopic) {
        this.uploadCompletedTopic = uploadCompletedTopic;
    }
}

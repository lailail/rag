package com.xm.rag.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * MinIO 连接配置。
 */
@Validated
@ConfigurationProperties(prefix = "rag.storage.minio")
public class MinioProperties {

    /**
     * MinIO 服务端点。
     */
    @NotBlank
    private String endpoint;

    /**
     * MinIO 访问密钥。
     */
    @NotBlank
    private String accessKey;

    /**
     * MinIO 密钥。
     */
    @NotBlank
    private String secretKey;

    /**
     * 默认文档桶。
     */
    @NotBlank
    private String bucket;

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getAccessKey() {
        return accessKey;
    }

    public void setAccessKey(String accessKey) {
        this.accessKey = accessKey;
    }

    public String getSecretKey() {
        return secretKey;
    }

    public void setSecretKey(String secretKey) {
        this.secretKey = secretKey;
    }

    public String getBucket() {
        return bucket;
    }

    public void setBucket(String bucket) {
        this.bucket = bucket;
    }
}

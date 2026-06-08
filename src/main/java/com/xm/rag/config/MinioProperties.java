package com.xm.rag.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * MinIO 连接配置。
 */
@Data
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
}

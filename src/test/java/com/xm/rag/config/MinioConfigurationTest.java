package com.xm.rag.config;

import static org.assertj.core.api.Assertions.assertThat;

import io.minio.MinioClient;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/**
 * MinIO 配置测试。
 */
class MinioConfigurationTest {

    /**
     * 使用轻量上下文验证 MinIO Bean 注册。
     */
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
        .withUserConfiguration(MinioConfiguration.class)
        .withPropertyValues(
            "rag.storage.minio.endpoint=http://localhost:19000",
            "rag.storage.minio.access-key=minioadmin",
            "rag.storage.minio.secret-key=change_me_minio",
            "rag.storage.minio.bucket=rag-docs"
        );

    /**
     * 验证 MinIO 客户端和配置类可以正常注册。
     */
    @Test
    void shouldRegisterMinioClientAndProperties() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(MinioClient.class);
            assertThat(context).hasSingleBean(MinioProperties.class);
            MinioProperties properties = context.getBean(MinioProperties.class);
            assertThat(properties.getBucket()).isEqualTo("rag-docs");
        });
    }
}

package com.xm.rag.ingestion.infrastructure;

import com.xm.rag.ingestion.port.DocumentBinaryStorage;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import java.io.InputStream;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 基于 MinIO 的文档二进制读取实现。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "rag.parse", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MinioDocumentBinaryStorage implements DocumentBinaryStorage {

    private final MinioClient minioClient;

    /**
     * 构造读取实现。
     *
     * @param minioClient MinIO 客户端
     */
    public MinioDocumentBinaryStorage(MinioClient minioClient) {
        this.minioClient = minioClient;
    }

    @Override
    public InputStream openStream(String bucket, String objectKey) {
        try {
            log.info("准备从 MinIO 读取文档 bucket={} objectKey={}", bucket, objectKey);
            return minioClient.getObject(GetObjectArgs.builder()
                .bucket(bucket)
                .object(objectKey)
                .build());
        } catch (Exception exception) {
            log.error("从 MinIO 读取文档失败 bucket={} objectKey={}", bucket, objectKey, exception);
            throw new IllegalStateException("从 MinIO 读取文档失败", exception);
        }
    }
}

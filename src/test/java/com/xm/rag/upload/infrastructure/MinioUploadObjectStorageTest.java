package com.xm.rag.upload.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xm.rag.config.MinioProperties;
import com.xm.rag.upload.domain.PartUploadDescriptor;
import com.xm.rag.upload.domain.UploadSession;
import io.minio.MinioClient;
import io.minio.ObjectWriteResponse;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * MinIO 上传存储适配器测试。
 */
class MinioUploadObjectStorageTest {

    /**
     * 验证会为每个分片生成预签名上传地址。
     */
    @Test
    void shouldGeneratePresignedUrlsForAllParts() throws Exception {
        MinioClient minioClient = mock(MinioClient.class);
        MinioProperties properties = new MinioProperties();
        properties.setEndpoint("http://localhost:19000");
        properties.setAccessKey("minioadmin");
        properties.setSecretKey("change_me_minio");
        properties.setBucket("rag-docs");

        when(minioClient.getPresignedObjectUrl(any())).thenReturn("https://minio.local/upload");

        MinioUploadObjectStorage storage = new MinioUploadObjectStorage(minioClient, properties);
        UploadSession session = UploadSession.newSession(
            "session-1",
            "tenant-a",
            "kb-a",
            "rag-docs",
            "example.pdf",
            "application/pdf",
            11L * 1024 * 1024,
            5L * 1024 * 1024,
            3,
            Instant.parse("2026-06-05T12:00:00Z"),
            120
        );

        List<PartUploadDescriptor> descriptors = storage.preparePartUpload(session);

        assertThat(descriptors).hasSize(3);
        assertThat(descriptors.get(0).getUploadUrl()).isEqualTo("https://minio.local/upload");
        verify(minioClient).bucketExists(any());
        verify(minioClient, times(3)).getPresignedObjectUrl(any());
    }

    /**
     * 验证完成上传时会调用 MinIO composeObject。
     */
    @Test
    void shouldComposeTemporaryPartObjectsIntoFinalObject() throws Exception {
        MinioClient minioClient = mock(MinioClient.class);
        MinioProperties properties = new MinioProperties();
        properties.setEndpoint("http://localhost:19000");
        properties.setAccessKey("minioadmin");
        properties.setSecretKey("change_me_minio");
        properties.setBucket("rag-docs");

        when(minioClient.bucketExists(any())).thenReturn(true);
        when(minioClient.composeObject(any())).thenReturn(mock(ObjectWriteResponse.class));

        MinioUploadObjectStorage storage = new MinioUploadObjectStorage(minioClient, properties);
        UploadSession session = UploadSession.newSession(
            "session-1",
            "tenant-a",
            "kb-a",
            "rag-docs",
            "example.pdf",
            "application/pdf",
            11L * 1024 * 1024,
            5L * 1024 * 1024,
            3,
            Instant.parse("2026-06-05T12:00:00Z"),
            120
        );

        storage.composeUploadedParts(session);

        verify(minioClient).composeObject(any());
    }

    /**
     * 验证会删除会话对应的临时分片对象。
     */
    @Test
    void shouldCleanupTemporaryPartObjects() throws Exception {
        MinioClient minioClient = mock(MinioClient.class);
        MinioProperties properties = new MinioProperties();
        properties.setEndpoint("http://localhost:19000");
        properties.setAccessKey("minioadmin");
        properties.setSecretKey("change_me_minio");
        properties.setBucket("rag-docs");

        when(minioClient.bucketExists(any())).thenReturn(true);

        MinioUploadObjectStorage storage = new MinioUploadObjectStorage(minioClient, properties);
        UploadSession session = UploadSession.newSession(
            "session-1",
            "tenant-a",
            "kb-a",
            "rag-docs",
            "example.pdf",
            "application/pdf",
            11L * 1024 * 1024,
            5L * 1024 * 1024,
            3,
            Instant.parse("2026-06-05T12:00:00Z"),
            120
        );

        storage.cleanupTemporaryParts(session);

        verify(minioClient, times(3)).removeObject(any());
    }
}

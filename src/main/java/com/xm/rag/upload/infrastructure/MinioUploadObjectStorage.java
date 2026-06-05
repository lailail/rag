package com.xm.rag.upload.infrastructure;

import com.xm.rag.config.MinioProperties;
import com.xm.rag.upload.domain.PartUploadDescriptor;
import com.xm.rag.upload.domain.UploadSession;
import com.xm.rag.upload.port.UploadObjectStorage;
import io.minio.BucketExistsArgs;
import io.minio.ComposeObjectArgs;
import io.minio.ComposeSource;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.http.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 基于 MinIO 的上传对象存储实现。
 */
@Component
@ConditionalOnProperty(prefix = "rag.upload", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MinioUploadObjectStorage implements UploadObjectStorage {

    private final MinioClient minioClient;
    private final MinioProperties minioProperties;

    /**
     * 构造对象存储实现。
     *
     * @param minioClient MinIO 客户端
     * @param minioProperties MinIO 配置
     */
    public MinioUploadObjectStorage(MinioClient minioClient, MinioProperties minioProperties) {
        this.minioClient = minioClient;
        this.minioProperties = minioProperties;
    }

    @Override
    public List<PartUploadDescriptor> preparePartUpload(UploadSession session) {
        ensureBucketExists(session.bucket());
        List<PartUploadDescriptor> descriptors = new ArrayList<>();
        for (int partNumber = 1; partNumber <= session.partCount(); partNumber++) {
            String objectKey = session.partObjectKey(partNumber);
            String uploadUrl = getPresignedPutUrl(session.bucket(), objectKey);
            descriptors.add(new PartUploadDescriptor(partNumber, objectKey, uploadUrl));
        }
        return descriptors;
    }

    @Override
    public void composeUploadedParts(UploadSession session) {
        ensureBucketExists(session.bucket());
        List<ComposeSource> sources = new ArrayList<>();
        for (int partNumber = 1; partNumber <= session.partCount(); partNumber++) {
            sources.add(ComposeSource.builder()
                .bucket(session.bucket())
                .object(session.partObjectKey(partNumber))
                .build());
        }

        try {
            minioClient.composeObject(ComposeObjectArgs.builder()
                .bucket(session.bucket())
                .object(session.finalObjectKey())
                .sources(sources)
                .build());
        } catch (Exception exception) {
            throw new IllegalStateException("MinIO 合并对象失败", exception);
        }
    }

    private void ensureBucketExists(String bucket) {
        try {
            boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
            if (!exists) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }
        } catch (Exception exception) {
            throw new IllegalStateException("MinIO 桶检查失败", exception);
        }
    }

    private String getPresignedPutUrl(String bucket, String objectKey) {
        try {
            return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                .method(Method.PUT)
                .bucket(bucket)
                .object(objectKey)
                .expiry(2, TimeUnit.HOURS)
                .build());
        } catch (Exception exception) {
            throw new IllegalStateException("生成预签名上传地址失败", exception);
        }
    }
}

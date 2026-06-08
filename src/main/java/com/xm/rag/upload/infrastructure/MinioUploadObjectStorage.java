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
import io.minio.RemoveObjectArgs;
import io.minio.http.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 基于 MinIO 的上传对象存储实现。
 */
@Slf4j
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
        log.info(
            "准备生成分片上传地址 tenantId={} sessionId={} bucket={} partCount={}",
            session.getTenantId(),
            session.getSessionId(),
            session.getBucket(),
            session.getPartCount()
        );
        ensureBucketExists(session.getBucket());
        List<PartUploadDescriptor> descriptors = new ArrayList<>();
        for (int partNumber = 1; partNumber <= session.getPartCount(); partNumber++) {
            String objectKey = session.partObjectKey(partNumber);
            String uploadUrl = getPresignedPutUrl(session.getBucket(), objectKey);
            descriptors.add(new PartUploadDescriptor(partNumber, objectKey, uploadUrl));
        }
        log.info(
            "分片上传地址生成完成 tenantId={} sessionId={} bucket={} generatedCount={}",
            session.getTenantId(),
            session.getSessionId(),
            session.getBucket(),
            descriptors.size()
        );
        return descriptors;
    }

    @Override
    public void composeUploadedParts(UploadSession session) {
        log.info(
            "开始合并分片对象 tenantId={} sessionId={} bucket={} finalObjectKey={} partCount={}",
            session.getTenantId(),
            session.getSessionId(),
            session.getBucket(),
            session.getFinalObjectKey(),
            session.getPartCount()
        );
        ensureBucketExists(session.getBucket());
        List<ComposeSource> sources = new ArrayList<>();
        // compose 的 source 顺序必须和分片顺序一致，否则最终对象内容会错乱。
        for (int partNumber = 1; partNumber <= session.getPartCount(); partNumber++) {
            sources.add(ComposeSource.builder()
                .bucket(session.getBucket())
                .object(session.partObjectKey(partNumber))
                .build());
        }

        try {
            minioClient.composeObject(ComposeObjectArgs.builder()
                .bucket(session.getBucket())
                .object(session.getFinalObjectKey())
                .sources(sources)
                .build());
            log.info(
                "分片对象合并完成 tenantId={} sessionId={} bucket={} finalObjectKey={}",
                session.getTenantId(),
                session.getSessionId(),
                session.getBucket(),
                session.getFinalObjectKey()
            );
        } catch (Exception exception) {
            log.error(
                "分片对象合并失败 tenantId={} sessionId={} bucket={} finalObjectKey={}",
                session.getTenantId(),
                session.getSessionId(),
                session.getBucket(),
                session.getFinalObjectKey(),
                exception
            );
            throw new IllegalStateException("MinIO 合并对象失败", exception);
        }
    }

    @Override
    public void cleanupTemporaryParts(UploadSession session) {
        log.info(
            "开始清理临时分片对象 tenantId={} sessionId={} bucket={} tempObjectPrefix={} partCount={}",
            session.getTenantId(),
            session.getSessionId(),
            session.getBucket(),
            session.getTempObjectPrefix(),
            session.getPartCount()
        );
        ensureBucketExists(session.getBucket());
        try {
            for (int partNumber = 1; partNumber <= session.getPartCount(); partNumber++) {
                minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(session.getBucket())
                    .object(session.partObjectKey(partNumber))
                    .build());
            }
            log.info(
                "临时分片对象清理完成 tenantId={} sessionId={} bucket={} tempObjectPrefix={} partCount={}",
                session.getTenantId(),
                session.getSessionId(),
                session.getBucket(),
                session.getTempObjectPrefix(),
                session.getPartCount()
            );
        } catch (Exception exception) {
            log.error(
                "临时分片对象清理失败 tenantId={} sessionId={} bucket={} tempObjectPrefix={}",
                session.getTenantId(),
                session.getSessionId(),
                session.getBucket(),
                session.getTempObjectPrefix(),
                exception
            );
            throw new IllegalStateException("MinIO 清理临时分片对象失败", exception);
        }
    }

    /**
     * 确保目标桶存在。
     *
     * @param bucket 目标桶
     */
    private void ensureBucketExists(String bucket) {
        try {
            boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
            if (!exists) {
                log.warn("检测到 MinIO 桶不存在，准备创建 bucket={}", bucket);
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
                log.info("MinIO 桶创建完成 bucket={}", bucket);
            }
        } catch (Exception exception) {
            log.error("MinIO 桶检查失败 bucket={}", bucket, exception);
            throw new IllegalStateException("MinIO 桶检查失败", exception);
        }
    }

    /**
     * 生成预签名上传地址。
     *
     * @param bucket 桶名
     * @param objectKey 对象键
     * @return 预签名地址
     */
    private String getPresignedPutUrl(String bucket, String objectKey) {
        try {
            return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                .method(Method.PUT)
                .bucket(bucket)
                .object(objectKey)
                .expiry(2, TimeUnit.HOURS)
                .build());
        } catch (Exception exception) {
            log.error("生成预签名上传地址失败 bucket={} objectKey={}", bucket, objectKey, exception);
            throw new IllegalStateException("生成预签名上传地址失败", exception);
        }
    }
}

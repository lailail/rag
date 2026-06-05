package com.xm.rag.upload.persistence;

import com.xm.rag.upload.domain.UploadSession;
import com.xm.rag.upload.domain.UploadSessionStatus;
import com.xm.rag.upload.persistence.entity.UploadSessionEntity;
import com.xm.rag.upload.persistence.mapper.UploadSessionMapper;
import com.xm.rag.upload.port.UploadSessionRepository;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * 基于 MyBatis-Plus 的上传会话仓储实现。
 */
@Repository
@ConditionalOnProperty(prefix = "rag.upload", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MybatisUploadSessionRepository implements UploadSessionRepository {

    private final UploadSessionMapper uploadSessionMapper;

    /**
     * 构造仓储实现。
     *
     * @param uploadSessionMapper mapper
     */
    public MybatisUploadSessionRepository(UploadSessionMapper uploadSessionMapper) {
        this.uploadSessionMapper = uploadSessionMapper;
    }

    @Override
    public void save(UploadSession session) {
        uploadSessionMapper.insert(toEntity(session));
    }

    @Override
    public Optional<UploadSession> findById(String sessionId) {
        return Optional.ofNullable(uploadSessionMapper.selectById(sessionId)).map(this::toDomain);
    }

    @Override
    public void update(UploadSession session) {
        uploadSessionMapper.updateById(toEntity(session));
    }

    private UploadSessionEntity toEntity(UploadSession session) {
        UploadSessionEntity entity = new UploadSessionEntity();
        entity.setId(session.sessionId());
        entity.setTenantId(session.tenantId());
        entity.setKbId(session.kbId());
        entity.setBucket(session.bucket());
        entity.setFileName(session.fileName());
        entity.setContentType(session.contentType());
        entity.setFileSize(session.fileSize());
        entity.setPartSize(session.partSize());
        entity.setPartCount(session.partCount());
        entity.setFinalObjectKey(session.finalObjectKey());
        entity.setTempObjectPrefix(session.tempObjectPrefix());
        entity.setStatus(session.status().name());
        entity.setExpiresAt(toLocalDateTime(session.expiresAt()));
        entity.setCreatedAt(toLocalDateTime(session.createdAt()));
        entity.setUpdatedAt(toLocalDateTime(session.updatedAt()));
        return entity;
    }

    private UploadSession toDomain(UploadSessionEntity entity) {
        return new UploadSession(
            entity.getId(),
            entity.getTenantId(),
            entity.getKbId(),
            entity.getBucket(),
            entity.getFileName(),
            entity.getContentType(),
            entity.getFileSize(),
            entity.getPartSize(),
            entity.getPartCount(),
            entity.getFinalObjectKey(),
            entity.getTempObjectPrefix(),
            UploadSessionStatus.valueOf(entity.getStatus()),
            toInstant(entity.getExpiresAt()),
            toInstant(entity.getCreatedAt()),
            toInstant(entity.getUpdatedAt())
        );
    }

    private LocalDateTime toLocalDateTime(Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    private Instant toInstant(LocalDateTime localDateTime) {
        return localDateTime.toInstant(ZoneOffset.UTC);
    }
}

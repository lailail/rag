package com.xm.rag.upload.persistence;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xm.rag.upload.domain.UploadSession;
import com.xm.rag.upload.domain.UploadSessionStatus;
import com.xm.rag.upload.persistence.entity.UploadSessionEntity;
import com.xm.rag.upload.persistence.mapper.UploadSessionMapper;
import com.xm.rag.upload.port.UploadSessionRepository;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * 基于 MyBatis-Plus 的上传会话仓储实现。
 */
@Slf4j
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
        log.info(
            "保存上传会话 tenantId={} kbId={} sessionId={} status={}",
            session.getTenantId(),
            session.getKbId(),
            session.getSessionId(),
            session.getStatus()
        );
        uploadSessionMapper.insert(toEntity(session));
    }

    @Override
    public Optional<UploadSession> findById(String sessionId) {
        Optional<UploadSession> session = Optional.ofNullable(uploadSessionMapper.selectById(sessionId)).map(this::toDomain);
        log.info("查询上传会话 sessionId={} found={}", sessionId, session.isPresent());
        return session;
    }

    @Override
    public void update(UploadSession session) {
        log.info(
            "更新上传会话 tenantId={} kbId={} sessionId={} status={}",
            session.getTenantId(),
            session.getKbId(),
            session.getSessionId(),
            session.getStatus()
        );
        uploadSessionMapper.updateById(toEntity(session));
    }

    @Override
    public List<UploadSession> findExpiredSessions(Instant now, int limit) {
        LocalDateTime nowLocalDateTime = toLocalDateTime(now);
        List<UploadSession> sessions = uploadSessionMapper.selectList(new LambdaQueryWrapper<UploadSessionEntity>()
                .lt(UploadSessionEntity::getExpiresAt, nowLocalDateTime)
                .in(UploadSessionEntity::getStatus, UploadSessionStatus.INITIATED.name(), UploadSessionStatus.UPLOADING.name())
                .last("LIMIT " + limit))
            .stream()
            .map(this::toDomain)
            .toList();
        log.info("查询过期上传会话 now={} limit={} count={}", now, limit, sessions.size());
        return sessions;
    }

    /**
     * 将领域对象转换为持久化实体。
     *
     * @param session 领域对象
     * @return 持久化实体
     */
    private UploadSessionEntity toEntity(UploadSession session) {
        UploadSessionEntity entity = new UploadSessionEntity();
        entity.setId(session.getSessionId());
        entity.setTenantId(session.getTenantId());
        entity.setKbId(session.getKbId());
        entity.setBucket(session.getBucket());
        entity.setFileName(session.getFileName());
        entity.setContentType(session.getContentType());
        entity.setFileSize(session.getFileSize());
        entity.setPartSize(session.getPartSize());
        entity.setPartCount(session.getPartCount());
        entity.setFinalObjectKey(session.getFinalObjectKey());
        entity.setTempObjectPrefix(session.getTempObjectPrefix());
        entity.setStatus(session.getStatus().name());
        entity.setExpiresAt(toLocalDateTime(session.getExpiresAt()));
        entity.setCreatedAt(toLocalDateTime(session.getCreatedAt()));
        entity.setUpdatedAt(toLocalDateTime(session.getUpdatedAt()));
        return entity;
    }

    /**
     * 将持久化实体转换为领域对象。
     *
     * @param entity 持久化实体
     * @return 领域对象
     */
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

    /**
     * 转换为 UTC 本地时间。
     *
     * @param instant 时间点
     * @return UTC 本地时间
     */
    private LocalDateTime toLocalDateTime(Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    /**
     * 转换为 UTC 时间点。
     *
     * @param localDateTime 本地时间
     * @return UTC 时间点
     */
    private Instant toInstant(LocalDateTime localDateTime) {
        return localDateTime.toInstant(ZoneOffset.UTC);
    }
}

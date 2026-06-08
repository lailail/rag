package com.xm.rag.upload.application;

import com.xm.rag.upload.domain.UploadSession;
import com.xm.rag.upload.port.UploadObjectStorage;
import com.xm.rag.upload.port.UploadSessionRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 上传会话清理应用服务。
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "rag.upload", name = "enabled", havingValue = "true", matchIfMissing = true)
public class UploadSessionCleanupApplicationService {

    private final UploadSessionRepository sessionRepository;
    private final UploadObjectStorage objectStorage;
    private final Clock clock;
    private final UploadProperties properties;

    /**
     * 构造清理服务。
     *
     * @param sessionRepository 上传会话仓储
     * @param objectStorage 对象存储端口
     * @param clock 系统时钟
     * @param properties 上传配置
     */
    public UploadSessionCleanupApplicationService(UploadSessionRepository sessionRepository,
                                                  UploadObjectStorage objectStorage,
                                                  Clock clock,
                                                  UploadProperties properties) {
        this.sessionRepository = sessionRepository;
        this.objectStorage = objectStorage;
        this.clock = clock;
        this.properties = properties;
    }

    /**
     * 清理指定会话的临时分片对象，失败时仅记录日志，避免主链路因为清理失败而回滚。
     *
     * @param session 上传会话
     */
    public void cleanupTemporaryPartsSafely(UploadSession session) {
        try {
            objectStorage.cleanupTemporaryParts(session);
        } catch (Exception exception) {
            log.warn(
                "清理上传临时分片对象失败 tenantId={} kbId={} sessionId={} tempObjectPrefix={}",
                session.getTenantId(),
                session.getKbId(),
                session.getSessionId(),
                session.getTempObjectPrefix(),
                exception
            );
        }
    }

    /**
     * 清理已经过期的上传会话及其临时分片对象。
     */
    public void cleanupExpiredUploadSessions() {
        Instant now = clock.instant();
        List<UploadSession> expiredSessions = sessionRepository.findExpiredSessions(now, properties.getCleanupBatchSize());
        if (expiredSessions.isEmpty()) {
            return;
        }
        log.info("扫描到过期上传会话 count={}", expiredSessions.size());
        for (UploadSession session : expiredSessions) {
            objectStorage.cleanupTemporaryParts(session);
            sessionRepository.update(session.markFailed(now));
            log.info(
                "过期上传会话清理完成 tenantId={} kbId={} sessionId={} tempObjectPrefix={}",
                session.getTenantId(),
                session.getKbId(),
                session.getSessionId(),
                session.getTempObjectPrefix()
            );
        }
    }
}

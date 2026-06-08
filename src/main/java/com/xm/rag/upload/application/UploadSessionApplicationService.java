package com.xm.rag.upload.application;

import com.xm.rag.upload.domain.DocumentIndexTaskIds;
import com.xm.rag.upload.domain.UploadCompletedEvent;
import com.xm.rag.upload.domain.UploadSession;
import com.xm.rag.upload.port.DocumentTaskRepository;
import com.xm.rag.upload.port.UploadEventPublisher;
import com.xm.rag.upload.port.UploadObjectStorage;
import com.xm.rag.upload.port.UploadProgressStore;
import com.xm.rag.upload.port.UploadSessionRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 上传会话应用服务。
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "rag.upload", name = "enabled", havingValue = "true", matchIfMissing = true)
public class UploadSessionApplicationService {

    private final UploadSessionRepository sessionRepository;
    private final UploadProgressStore progressStore;
    private final UploadObjectStorage objectStorage;
    private final DocumentTaskRepository documentTaskRepository;
    private final UploadEventPublisher eventPublisher;
    private final UploadSessionCleanupApplicationService cleanupApplicationService;
    private final Clock clock;
    private final UploadProperties properties;

    /**
     * 构造应用服务。
     *
     * @param sessionRepository 上传会话仓储
     * @param progressStore 上传进度存储
     * @param objectStorage 上传对象存储
     * @param documentTaskRepository 文档任务仓储
     * @param eventPublisher 上传完成事件发布器
     * @param cleanupApplicationService 上传清理应用服务
     * @param clock 系统时钟
     * @param properties 上传配置
     */
    public UploadSessionApplicationService(UploadSessionRepository sessionRepository,
                                           UploadProgressStore progressStore,
                                           UploadObjectStorage objectStorage,
                                           DocumentTaskRepository documentTaskRepository,
                                           UploadEventPublisher eventPublisher,
                                           UploadSessionCleanupApplicationService cleanupApplicationService,
                                           Clock clock,
                                           UploadProperties properties) {
        this.sessionRepository = sessionRepository;
        this.progressStore = progressStore;
        this.objectStorage = objectStorage;
        this.documentTaskRepository = documentTaskRepository;
        this.eventPublisher = eventPublisher;
        this.cleanupApplicationService = cleanupApplicationService;
        this.clock = clock;
        this.properties = properties;
    }

    /**
     * 初始化上传会话。
     *
     * @param command 初始化命令
     * @return 初始化结果
     */
    public InitUploadSessionResult initUploadSession(InitUploadSessionCommand command) {
        long partSize = resolvePartSize(command.getRequestedPartSize(), command.getFileSize());
        int partCount = Math.toIntExact((command.getFileSize() + partSize - 1) / partSize);
        if (partCount > properties.getMaxParts()) {
            log.warn(
                "初始化上传会话失败，分片数量超过限制 tenantId={} kbId={} fileName={} fileSize={} partSize={} partCount={} maxParts={}",
                command.getTenantId(),
                command.getKbId(),
                command.getFileName(),
                command.getFileSize(),
                partSize,
                partCount,
                properties.getMaxParts()
            );
            throw new IllegalArgumentException("分片数量超过系统限制");
        }

        log.info(
            "初始化上传会话 tenantId={} kbId={} fileName={} fileSize={} partSize={} partCount={}",
            command.getTenantId(),
            command.getKbId(),
            command.getFileName(),
            command.getFileSize(),
            partSize,
            partCount
        );

        Instant now = clock.instant();
        // 上传会话在创建时就固定对象路径规则，后续断点续传和对象合并都依赖这组稳定键。
        UploadSession session = UploadSession.newSession(
            UUID.randomUUID().toString(),
            command.getTenantId(),
            command.getKbId(),
            properties.getBucket(),
            command.getFileName(),
            command.getContentType(),
            command.getFileSize(),
            partSize,
            partCount,
            now,
            properties.getSessionTtlMinutes()
        );

        sessionRepository.save(session);
        // 先初始化位图，再下发预签名地址，避免客户端拿到地址后服务端还没有准备好进度槽位。
        progressStore.initialize(session.getSessionId(), partCount);
        List<com.xm.rag.upload.domain.PartUploadDescriptor> parts = objectStorage.preparePartUpload(session);

        log.info(
            "上传会话初始化完成 tenantId={} kbId={} sessionId={} bucket={} finalObjectKey={} partCount={}",
            session.getTenantId(),
            session.getKbId(),
            session.getSessionId(),
            session.getBucket(),
            session.getFinalObjectKey(),
            session.getPartCount()
        );

        return new InitUploadSessionResult(
            session.getSessionId(),
            session.getBucket(),
            session.getFinalObjectKey(),
            session.getPartSize(),
            session.getPartCount(),
            session.getExpiresAt(),
            parts
        );
    }

    /**
     * 标记分片上传完成。
     *
     * @param command 命令
     * @return 标记结果
     */
    public MarkUploadPartCompletedResult markPartCompleted(MarkUploadPartCompletedCommand command) {
        UploadSession session = sessionRepository.findById(command.getUploadSessionId())
            .orElseThrow(() -> new IllegalArgumentException("上传会话不存在"));

        progressStore.markPartCompleted(command.getUploadSessionId(), command.getPartNumber(), command.getEtag());
        long uploadedPartCount = progressStore.countUploadedParts(command.getUploadSessionId(), session.getPartCount());
        sessionRepository.update(session.markUploading(clock.instant()));

        log.info(
            "分片上传完成 tenantId={} sessionId={} partNumber={} uploadedPartCount={} totalPartCount={}",
            session.getTenantId(),
            command.getUploadSessionId(),
            command.getPartNumber(),
            uploadedPartCount,
            session.getPartCount()
        );

        return new MarkUploadPartCompletedResult(
            command.getUploadSessionId(),
            uploadedPartCount,
            session.getPartCount(),
            uploadedPartCount >= session.getPartCount()
        );
    }

    /**
     * 完成上传会话。
     *
     * @param command 命令
     * @return 完成结果
     */
    @Transactional
    public CompleteUploadResult completeUploadSession(CompleteUploadCommand command) {
        UploadSession session = sessionRepository.findById(command.getUploadSessionId())
            .orElseThrow(() -> new IllegalArgumentException("上传会话不存在"));

        long uploadedPartCount = progressStore.countUploadedParts(command.getUploadSessionId(), session.getPartCount());
        if (uploadedPartCount < session.getPartCount()) {
            log.warn(
                "完成上传会话失败，仍有分片未上传 tenantId={} kbId={} sessionId={} uploadedPartCount={} totalPartCount={}",
                session.getTenantId(),
                session.getKbId(),
                session.getSessionId(),
                uploadedPartCount,
                session.getPartCount()
            );
            throw new IllegalStateException("仍有分片未完成上传");
        }

        log.info(
            "开始完成上传会话 tenantId={} kbId={} sessionId={} uploadedPartCount={} totalPartCount={}",
            session.getTenantId(),
            session.getKbId(),
            session.getSessionId(),
            uploadedPartCount,
            session.getPartCount()
        );

        // 先合并最终对象，再创建业务文档和索引任务，避免数据库里出现指向不存在对象的脏记录。
        objectStorage.composeUploadedParts(session);
        DocumentIndexTaskIds ids = documentTaskRepository.createDocumentAndTask(session);
        UploadSession completedSession = session.markCompleted(clock.instant());
        sessionRepository.update(completedSession);

        log.info(
            "上传会话完成并创建解析任务 tenantId={} kbId={} sessionId={} documentId={} indexTaskId={} finalObjectKey={}",
            completedSession.getTenantId(),
            completedSession.getKbId(),
            completedSession.getSessionId(),
            ids.getDocumentId(),
            ids.getIndexTaskId(),
            completedSession.getFinalObjectKey()
        );

        eventPublisher.publish(new UploadCompletedEvent(
            completedSession.getSessionId(),
            completedSession.getTenantId(),
            completedSession.getKbId(),
            ids.getDocumentId(),
            ids.getIndexTaskId(),
            completedSession.getBucket(),
            completedSession.getFinalObjectKey()
        ));

        // 临时分片对象清理是收尾动作，失败时由定时兜底清理接管，不阻塞主链路完成。
        cleanupApplicationService.cleanupTemporaryPartsSafely(completedSession);

        log.info(
            "上传完成事件已发布 tenantId={} sessionId={} documentId={} indexTaskId={}",
            completedSession.getTenantId(),
            completedSession.getSessionId(),
            ids.getDocumentId(),
            ids.getIndexTaskId()
        );

        return new CompleteUploadResult(
            completedSession.getSessionId(),
            ids.getDocumentId(),
            ids.getIndexTaskId(),
            completedSession.getFinalObjectKey()
        );
    }

    /**
     * 解析并约束最终使用的分片大小。
     *
     * @param requestedPartSize 请求分片大小
     * @param fileSize 文件大小
     * @return 最终分片大小
     */
    private long resolvePartSize(Long requestedPartSize, long fileSize) {
        long candidate = requestedPartSize != null ? requestedPartSize : properties.getDefaultPartSizeBytes();
        if (candidate <= 0) {
            candidate = properties.getDefaultPartSizeBytes();
        }
        return Math.min(Math.max(candidate, 1024 * 1024L), Math.max(fileSize, 1024 * 1024L));
    }
}

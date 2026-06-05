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
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 上传会话应用服务。
 */
@Service
@ConditionalOnProperty(prefix = "rag.upload", name = "enabled", havingValue = "true", matchIfMissing = true)
public class UploadSessionApplicationService {

    private final UploadSessionRepository sessionRepository;
    private final UploadProgressStore progressStore;
    private final UploadObjectStorage objectStorage;
    private final DocumentTaskRepository documentTaskRepository;
    private final UploadEventPublisher eventPublisher;
    private final Clock clock;
    private final UploadProperties properties;

    /**
     * 构造应用服务。
     */
    public UploadSessionApplicationService(UploadSessionRepository sessionRepository,
                                           UploadProgressStore progressStore,
                                           UploadObjectStorage objectStorage,
                                           DocumentTaskRepository documentTaskRepository,
                                           UploadEventPublisher eventPublisher,
                                           Clock clock,
                                           UploadProperties properties) {
        this.sessionRepository = sessionRepository;
        this.progressStore = progressStore;
        this.objectStorage = objectStorage;
        this.documentTaskRepository = documentTaskRepository;
        this.eventPublisher = eventPublisher;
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
        long partSize = resolvePartSize(command.requestedPartSize(), command.fileSize());
        int partCount = Math.toIntExact((command.fileSize() + partSize - 1) / partSize);
        if (partCount > properties.maxParts()) {
            throw new IllegalArgumentException("分片数量超过系统限制");
        }

        Instant now = clock.instant();
        UploadSession session = UploadSession.newSession(
            UUID.randomUUID().toString(),
            command.tenantId(),
            command.kbId(),
            properties.bucket(),
            command.fileName(),
            command.contentType(),
            command.fileSize(),
            partSize,
            partCount,
            now,
            properties.sessionTtlMinutes()
        );

        sessionRepository.save(session);
        progressStore.initialize(session.sessionId(), partCount);
        List<com.xm.rag.upload.domain.PartUploadDescriptor> parts = objectStorage.preparePartUpload(session);

        return new InitUploadSessionResult(
            session.sessionId(),
            session.bucket(),
            session.finalObjectKey(),
            session.partSize(),
            session.partCount(),
            session.expiresAt(),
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
        UploadSession session = sessionRepository.findById(command.uploadSessionId())
            .orElseThrow(() -> new IllegalArgumentException("上传会话不存在"));

        progressStore.markPartCompleted(command.uploadSessionId(), command.partNumber(), command.etag());
        long uploadedPartCount = progressStore.countUploadedParts(command.uploadSessionId(), session.partCount());
        sessionRepository.update(session.markUploading(clock.instant()));

        return new MarkUploadPartCompletedResult(
            command.uploadSessionId(),
            uploadedPartCount,
            session.partCount(),
            uploadedPartCount >= session.partCount()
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
        UploadSession session = sessionRepository.findById(command.uploadSessionId())
            .orElseThrow(() -> new IllegalArgumentException("上传会话不存在"));

        long uploadedPartCount = progressStore.countUploadedParts(command.uploadSessionId(), session.partCount());
        if (uploadedPartCount < session.partCount()) {
            throw new IllegalStateException("仍有分片未完成上传");
        }

        objectStorage.composeUploadedParts(session);
        DocumentIndexTaskIds ids = documentTaskRepository.createDocumentAndTask(session);
        UploadSession completedSession = session.markCompleted(clock.instant());
        sessionRepository.update(completedSession);

        eventPublisher.publish(new UploadCompletedEvent(
            completedSession.sessionId(),
            completedSession.tenantId(),
            completedSession.kbId(),
            ids.documentId(),
            ids.indexTaskId(),
            completedSession.bucket(),
            completedSession.finalObjectKey()
        ));

        return new CompleteUploadResult(
            completedSession.sessionId(),
            ids.documentId(),
            ids.indexTaskId(),
            completedSession.finalObjectKey()
        );
    }

    private long resolvePartSize(Long requestedPartSize, long fileSize) {
        long candidate = requestedPartSize != null ? requestedPartSize : properties.defaultPartSizeBytes();
        if (candidate <= 0) {
            candidate = properties.defaultPartSizeBytes();
        }
        return Math.min(Math.max(candidate, 1024 * 1024L), Math.max(fileSize, 1024 * 1024L));
    }
}

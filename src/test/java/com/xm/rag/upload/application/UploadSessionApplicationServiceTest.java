package com.xm.rag.upload.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xm.rag.upload.domain.DocumentIndexTaskIds;
import com.xm.rag.upload.domain.PartUploadDescriptor;
import com.xm.rag.upload.domain.UploadCompletedEvent;
import com.xm.rag.upload.domain.UploadSession;
import com.xm.rag.upload.domain.UploadSessionStatus;
import com.xm.rag.upload.port.DocumentTaskRepository;
import com.xm.rag.upload.port.UploadEventPublisher;
import com.xm.rag.upload.port.UploadObjectStorage;
import com.xm.rag.upload.port.UploadProgressStore;
import com.xm.rag.upload.port.UploadSessionRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * 上传会话应用服务测试。
 */
class UploadSessionApplicationServiceTest {

    /**
     * 验证初始化上传会话时会计算分片并生成上传 URL。
     */
    @Test
    void shouldInitializeUploadSessionAndGeneratePartUrls() {
        UploadSessionRepository sessionRepository = mock(UploadSessionRepository.class);
        UploadProgressStore progressStore = mock(UploadProgressStore.class);
        UploadObjectStorage objectStorage = mock(UploadObjectStorage.class);
        DocumentTaskRepository documentTaskRepository = mock(DocumentTaskRepository.class);
        UploadEventPublisher eventPublisher = mock(UploadEventPublisher.class);
        UploadSessionCleanupApplicationService cleanupApplicationService = mock(UploadSessionCleanupApplicationService.class);
        Clock clock = Clock.fixed(Instant.parse("2026-06-05T12:00:00Z"), ZoneOffset.UTC);

        when(objectStorage.preparePartUpload(any(UploadSession.class))).thenAnswer(invocation -> {
            UploadSession session = invocation.getArgument(0);
            return List.of(
                new PartUploadDescriptor(1, session.partObjectKey(1), "https://minio.local/part-1"),
                new PartUploadDescriptor(2, session.partObjectKey(2), "https://minio.local/part-2"),
                new PartUploadDescriptor(3, session.partObjectKey(3), "https://minio.local/part-3")
            );
        });

        UploadSessionApplicationService service = new UploadSessionApplicationService(
            sessionRepository,
            progressStore,
            objectStorage,
            documentTaskRepository,
            eventPublisher,
            cleanupApplicationService,
            clock,
            new UploadProperties()
        );

        InitUploadSessionCommand command = new InitUploadSessionCommand(
            "tenant-a",
            "kb-a",
            "example.pdf",
            "application/pdf",
            11L * 1024 * 1024,
            null
        );

        InitUploadSessionResult result = service.initUploadSession(command);

        assertThat(result.getPartCount()).isEqualTo(3);
        assertThat(result.getParts()).hasSize(3);
        assertThat(result.getBucket()).isEqualTo("rag-docs");
        verify(sessionRepository).save(any(UploadSession.class));
        verify(progressStore).initialize(result.getUploadSessionId(), 3);
        verify(objectStorage).preparePartUpload(any(UploadSession.class));
    }

    /**
     * 验证完成上传时会合并对象、创建文档任务并发送事件。
     */
    @Test
    void shouldComposeUploadedPartsAndPublishEventWhenCompletingUpload() {
        UploadSessionRepository sessionRepository = mock(UploadSessionRepository.class);
        UploadProgressStore progressStore = mock(UploadProgressStore.class);
        UploadObjectStorage objectStorage = mock(UploadObjectStorage.class);
        DocumentTaskRepository documentTaskRepository = mock(DocumentTaskRepository.class);
        UploadEventPublisher eventPublisher = mock(UploadEventPublisher.class);
        UploadSessionCleanupApplicationService cleanupApplicationService = mock(UploadSessionCleanupApplicationService.class);
        Clock clock = Clock.fixed(Instant.parse("2026-06-05T12:00:00Z"), ZoneOffset.UTC);

        UploadProperties properties = new UploadProperties();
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
            clock.instant(),
            properties.getSessionTtlMinutes()
        );

        when(sessionRepository.findById("session-1")).thenReturn(Optional.of(session));
        when(progressStore.countUploadedParts("session-1", 3)).thenReturn(3L);
        when(documentTaskRepository.createDocumentAndTask(any(UploadSession.class))).thenReturn(
            new DocumentIndexTaskIds("doc-1", "task-1")
        );

        UploadSessionApplicationService service = new UploadSessionApplicationService(
            sessionRepository,
            progressStore,
            objectStorage,
            documentTaskRepository,
            eventPublisher,
            cleanupApplicationService,
            clock,
            properties
        );

        CompleteUploadResult result = service.completeUploadSession(new CompleteUploadCommand("session-1"));

        assertThat(result.getDocumentId()).isEqualTo("doc-1");
        assertThat(result.getIndexTaskId()).isEqualTo("task-1");
        verify(objectStorage).composeUploadedParts(session);
        verify(cleanupApplicationService).cleanupTemporaryPartsSafely(any(UploadSession.class));
        verify(eventPublisher).publish(any(UploadCompletedEvent.class));
        verify(sessionRepository).update(any(UploadSession.class));
    }
}

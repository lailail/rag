package com.xm.rag.upload.application;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xm.rag.upload.domain.UploadSession;
import com.xm.rag.upload.port.UploadObjectStorage;
import com.xm.rag.upload.port.UploadSessionRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 上传会话清理应用服务测试。
 */
class UploadSessionCleanupApplicationServiceTest {

    /**
     * 验证会清理过期会话的临时分片对象并回写会话状态。
     */
    @Test
    void shouldCleanupExpiredUploadSessions() {
        UploadSessionRepository sessionRepository = mock(UploadSessionRepository.class);
        UploadObjectStorage objectStorage = mock(UploadObjectStorage.class);
        Clock clock = Clock.fixed(Instant.parse("2026-06-06T10:00:00Z"), ZoneOffset.UTC);

        UploadSession expiredSession = UploadSession.newSession(
            "session-1",
            "tenant-a",
            "kb-a",
            "rag-docs",
            "example.pdf",
            "application/pdf",
            11L * 1024 * 1024,
            5L * 1024 * 1024,
            3,
            Instant.parse("2026-06-06T07:00:00Z"),
            120
        );
        UploadProperties properties = new UploadProperties();
        properties.setCleanupBatchSize(50);

        when(sessionRepository.findExpiredSessions(clock.instant(), 50)).thenReturn(List.of(expiredSession));

        UploadSessionCleanupApplicationService service = new UploadSessionCleanupApplicationService(
            sessionRepository,
            objectStorage,
            clock,
            properties
        );

        service.cleanupExpiredUploadSessions();

        verify(objectStorage).cleanupTemporaryParts(expiredSession);
        verify(sessionRepository).update(any(UploadSession.class));
    }
}

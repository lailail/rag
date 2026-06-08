package com.xm.rag.ingestion.application;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xm.rag.ingestion.port.DocumentParsingRepository;
import com.xm.rag.upload.domain.UploadCompletedEvent;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 解析任务重试调度器测试。
 */
class ParseTaskRetrySchedulerTest {

    /**
     * 验证会扫描到期重试任务并重新进入解析链路。
     */
    @Test
    void shouldReplayRetryPendingParseTasks() {
        DocumentParsingRepository repository = mock(DocumentParsingRepository.class);
        DocumentParseApplicationService applicationService = mock(DocumentParseApplicationService.class);
        Clock clock = Clock.fixed(Instant.parse("2026-06-06T10:00:00Z"), ZoneOffset.UTC);
        DocumentParseProperties properties = new DocumentParseProperties();
        properties.setRetryBatchSize(50);

        UploadCompletedEvent retryEvent = new UploadCompletedEvent(
            "session-1",
            "tenant-a",
            "kb-a",
            "doc-1",
            "task-1",
            "rag-docs",
            "uploads/tenant-a/kb-a/session-1/final/example.pdf"
        );
        when(repository.findRetryableParseEvents(clock.instant(), 50)).thenReturn(List.of(retryEvent));

        ParseTaskRetryScheduler scheduler = new ParseTaskRetryScheduler(
            repository,
            applicationService,
            clock,
            properties
        );

        scheduler.retryDueTasks();

        verify(applicationService).processUploadCompletedEvent(retryEvent);
    }
}

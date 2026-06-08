package com.xm.rag.ingestion.application;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xm.rag.ingestion.port.DocumentParsingRepository;
import com.xm.rag.upload.domain.UploadCompletedEvent;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * 死信任务补偿应用服务测试。
 */
class ParseDeadLetterCompensationApplicationServiceTest {

    /**
     * 验证会将死信任务重新送回解析链路。
     */
    @Test
    void shouldReplayDeadLetteredParseTask() {
        DocumentParsingRepository repository = mock(DocumentParsingRepository.class);
        DocumentParseApplicationService applicationService = mock(DocumentParseApplicationService.class);

        UploadCompletedEvent deadLetterEvent = new UploadCompletedEvent(
            "session-1",
            "tenant-a",
            "kb-a",
            "doc-1",
            "task-1",
            "rag-docs",
            "uploads/tenant-a/kb-a/session-1/final/example.pdf"
        );
        when(repository.findDeadLetteredParseEvent("task-1")).thenReturn(Optional.of(deadLetterEvent));

        ParseDeadLetterCompensationApplicationService service = new ParseDeadLetterCompensationApplicationService(
            repository,
            applicationService
        );

        service.replayDeadLetteredTask("task-1");

        verify(applicationService).processUploadCompletedEvent(deadLetterEvent);
    }
}

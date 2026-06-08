package com.xm.rag.ingestion.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xm.rag.chunk.domain.DocumentParsedEvent;
import com.xm.rag.chunk.port.DocumentParsedEventPublisher;
import com.xm.rag.ingestion.domain.DocumentForParsing;
import com.xm.rag.ingestion.domain.ParsedDocument;
import com.xm.rag.ingestion.port.DocumentBinaryStorage;
import com.xm.rag.ingestion.port.DocumentParser;
import com.xm.rag.ingestion.port.DocumentParsingRepository;
import com.xm.rag.upload.domain.UploadCompletedEvent;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/**
 * 文档解析应用服务测试。
 */
class DocumentParseApplicationServiceTest {

    /**
     * 验证上传完成事件会触发文档解析并回写结果。
     */
    @Test
    void shouldParseDocumentAndPersistResult() {
        DocumentParsingRepository repository = mock(DocumentParsingRepository.class);
        DocumentBinaryStorage binaryStorage = mock(DocumentBinaryStorage.class);
        DocumentParser parser = mock(DocumentParser.class);
        DocumentParsedEventPublisher documentParsedEventPublisher = mock(DocumentParsedEventPublisher.class);
        Clock clock = Clock.fixed(Instant.parse("2026-06-05T14:00:00Z"), ZoneOffset.UTC);

        when(repository.findDocumentForParsing("doc-1", "task-1")).thenReturn(Optional.of(
            new DocumentForParsing(
                "doc-1",
                "tenant-a",
                "kb-a",
                "example.txt",
                "text/plain",
                "rag-docs",
                "uploads/final/example.txt"
            )
        ));
        when(binaryStorage.openStream("rag-docs", "uploads/final/example.txt")).thenReturn(
            new ByteArrayInputStream("hello rag".getBytes(StandardCharsets.UTF_8))
        );
        when(parser.parse(any(DocumentForParsing.class), any())).thenReturn(
            new ParsedDocument(
                "hello rag",
                9,
                "org.apache.tika.parser.txt.TXTParser",
                false,
                Map.of("Content-Type", "text/plain")
            )
        );
        when(repository.createChunkTask(any(DocumentForParsing.class), any())).thenReturn("chunk-task-1");

        DocumentParseApplicationService service = new DocumentParseApplicationService(
            repository,
            binaryStorage,
            parser,
            clock,
            documentParsedEventPublisher,
            new DocumentParseProperties()
        );

        service.processUploadCompletedEvent(new UploadCompletedEvent(
            "session-1",
            "tenant-a",
            "kb-a",
            "doc-1",
            "task-1",
            "rag-docs",
            "uploads/final/example.txt"
        ));

        verify(repository).markTaskRunning("task-1", clock.instant());
        verify(repository).markTaskSucceeded(any(ParsePersistenceCommand.class));
        verify(repository).createChunkTask(any(DocumentForParsing.class), any());
        verify(documentParsedEventPublisher).publish(any(DocumentParsedEvent.class));
    }

    /**
     * 验证解析失败时会回写失败状态，并交给后续调度器处理重试。
     */
    @Test
    void shouldMarkTaskFailedWhenParsingThrowsException() {
        DocumentParsingRepository repository = mock(DocumentParsingRepository.class);
        DocumentBinaryStorage binaryStorage = mock(DocumentBinaryStorage.class);
        DocumentParser parser = mock(DocumentParser.class);
        DocumentParsedEventPublisher documentParsedEventPublisher = mock(DocumentParsedEventPublisher.class);
        Clock clock = Clock.fixed(Instant.parse("2026-06-05T14:00:00Z"), ZoneOffset.UTC);
        DocumentParseProperties properties = new DocumentParseProperties();
        properties.setMaxRetryCount(3);
        properties.setRetryBackoffSeconds(300);

        when(repository.findDocumentForParsing("doc-1", "task-1")).thenReturn(Optional.of(
            new DocumentForParsing(
                "doc-1",
                "tenant-a",
                "kb-a",
                "example.txt",
                "text/plain",
                "rag-docs",
                "uploads/final/example.txt"
            )
        ));
        when(binaryStorage.openStream("rag-docs", "uploads/final/example.txt")).thenReturn(
            new ByteArrayInputStream("hello rag".getBytes(StandardCharsets.UTF_8))
        );
        when(parser.parse(any(DocumentForParsing.class), any()))
            .thenThrow(new IllegalStateException("tika parse failed"));
        when(repository.markTaskFailed(any(ParseFailureCommand.class))).thenReturn(
            new ParseFailureResult("retry_pending", 1, clock.instant().plusSeconds(300), null)
        );

        DocumentParseApplicationService service = new DocumentParseApplicationService(
            repository,
            binaryStorage,
            parser,
            clock,
            documentParsedEventPublisher,
            properties
        );

        service.processUploadCompletedEvent(new UploadCompletedEvent(
            "session-1",
            "tenant-a",
            "kb-a",
            "doc-1",
            "task-1",
            "rag-docs",
            "uploads/final/example.txt"
        ));

        ArgumentCaptor<ParseFailureCommand> commandCaptor = ArgumentCaptor.forClass(ParseFailureCommand.class);
        verify(repository, times(1)).markTaskFailed(commandCaptor.capture());

        ParseFailureCommand failureCommand = commandCaptor.getValue();
        assertThat(failureCommand.getDocumentId()).isEqualTo("doc-1");
        assertThat(failureCommand.getIndexTaskId()).isEqualTo("task-1");
        assertThat(failureCommand.getFailureReason()).isEqualTo("tika parse failed");
        assertThat(failureCommand.getMaxRetryCount()).isEqualTo(3);
        assertThat(failureCommand.getRetryBackoffSeconds()).isEqualTo(300);
        verify(documentParsedEventPublisher, times(0)).publish(any(DocumentParsedEvent.class));
    }
}

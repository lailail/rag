package com.xm.rag.ingestion.application;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

        DocumentParseApplicationService service = new DocumentParseApplicationService(
            repository,
            binaryStorage,
            parser,
            clock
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
    }

    /**
     * 验证解析失败时会回写失败状态并继续抛出异常。
     */
    @Test
    void shouldMarkTaskFailedWhenParsingThrowsException() {
        DocumentParsingRepository repository = mock(DocumentParsingRepository.class);
        DocumentBinaryStorage binaryStorage = mock(DocumentBinaryStorage.class);
        DocumentParser parser = mock(DocumentParser.class);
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
        when(parser.parse(any(DocumentForParsing.class), any()))
            .thenThrow(new IllegalStateException("tika parse failed"));

        DocumentParseApplicationService service = new DocumentParseApplicationService(
            repository,
            binaryStorage,
            parser,
            clock
        );

        assertThatThrownBy(() -> service.processUploadCompletedEvent(new UploadCompletedEvent(
            "session-1",
            "tenant-a",
            "kb-a",
            "doc-1",
            "task-1",
            "rag-docs",
            "uploads/final/example.txt"
        )))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("tika parse failed");

        verify(repository).markTaskFailed("doc-1", "task-1", "tika parse failed", clock.instant());
    }
}

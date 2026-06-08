package com.xm.rag.ingestion.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.xm.rag.ingestion.application.DocumentParseProperties;
import com.xm.rag.ingestion.domain.DocumentForParsing;
import com.xm.rag.ingestion.domain.ParsedDocument;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/**
 * Tika 文档解析器测试。
 */
class TikaDocumentParserTest {

    /**
     * 验证纯文本文件可以被 Tika 正常解析。
     */
    @Test
    void shouldParsePlainTextDocument() {
        DocumentParseProperties properties = new DocumentParseProperties();
        properties.setOcrEnabled(false);
        properties.setMaxContentCharacters(2000);

        TikaDocumentParser parser = new TikaDocumentParser(properties);
        DocumentForParsing document = new DocumentForParsing(
            "doc-1",
            "tenant-a",
            "kb-a",
            "example.txt",
            "text/plain",
            "rag-docs",
            "uploads/final/example.txt"
        );

        ParsedDocument parsedDocument = parser.parse(
            document,
            () -> new ByteArrayInputStream("hello tika".getBytes(StandardCharsets.UTF_8))
        );

        assertThat(parsedDocument.getText()).contains("hello tika");
        assertThat(parsedDocument.getContentLength()).isGreaterThan(0);
        assertThat(parsedDocument.getMetadata().get("Content-Type")).contains("text/plain");
    }
}

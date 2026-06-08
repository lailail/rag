package com.xm.rag.ingestion.infrastructure;

import com.xm.rag.ingestion.application.DocumentParseProperties;
import com.xm.rag.ingestion.domain.DocumentForParsing;
import com.xm.rag.ingestion.domain.ParsedDocument;
import com.xm.rag.ingestion.port.DocumentParser;
import java.io.InputStream;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.metadata.TikaCoreProperties;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.parser.microsoft.OfficeParserConfig;
import org.apache.tika.parser.ocr.TesseractOCRParser;
import org.apache.tika.parser.pdf.PDFParserConfig;
import org.apache.tika.parser.ocr.TesseractOCRConfig;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.xml.sax.ContentHandler;

/**
 * 基于 Tika 的统一文档解析器。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "rag.parse", name = "enabled", havingValue = "true", matchIfMissing = true)
public class TikaDocumentParser implements DocumentParser {

    private final DocumentParseProperties properties;

    /**
     * 构造解析器。
     *
     * @param properties 解析配置
     */
    public TikaDocumentParser(DocumentParseProperties properties) {
        this.properties = properties;
    }

    @Override
    public ParsedDocument parse(DocumentForParsing document, Supplier<InputStream> inputStreamSupplier) {
        log.info(
            "开始执行文档解析 tenantId={} documentId={} fileName={} mimeType={} ocrEnabled={}",
            document.getTenantId(),
            document.getDocumentId(),
            document.getFileName(),
            document.getMimeType(),
            properties.isOcrEnabled()
        );
        if (!properties.isOcrEnabled()) {
            return parseInternal(document, inputStreamSupplier, false);
        }

        try {
            return parseInternal(document, inputStreamSupplier, true);
        } catch (RuntimeException exception) {
            if (!properties.isFallbackToTextParseOnOcrFailure()) {
                log.error(
                    "OCR 解析失败且不允许回退 tenantId={} documentId={}",
                    document.getTenantId(),
                    document.getDocumentId(),
                    exception
                );
                throw exception;
            }
            log.warn(
                "OCR 解析失败，准备回退到纯文本解析 tenantId={} documentId={}",
                document.getTenantId(),
                document.getDocumentId(),
                exception
            );
            return parseInternal(document, inputStreamSupplier, false);
        }
    }

    private ParsedDocument parseInternal(DocumentForParsing document,
                                         Supplier<InputStream> inputStreamSupplier,
                                         boolean ocrApplied) {
        try (InputStream inputStream = inputStreamSupplier.get()) {
            AutoDetectParser parser = new AutoDetectParser();
            Metadata metadata = buildMetadata(document);
            ContentHandler contentHandler = new BodyContentHandler(properties.getMaxContentCharacters());
            ParseContext parseContext = buildParseContext(ocrApplied);

            parser.parse(inputStream, contentHandler, metadata, parseContext);

            String text = contentHandler.toString().trim();
            log.info(
                "文档解析器执行完成 tenantId={} documentId={} parserName={} contentLength={} ocrApplied={}",
                document.getTenantId(),
                document.getDocumentId(),
                resolveParserName(metadata, parser),
                text.length(),
                ocrApplied
            );
            return new ParsedDocument(
                text,
                text.length(),
                resolveParserName(metadata, parser),
                ocrApplied,
                toMetadataMap(metadata)
            );
        } catch (Exception exception) {
            log.error(
                "Tika 解析文档失败 tenantId={} documentId={} fileName={} ocrApplied={}",
                document.getTenantId(),
                document.getDocumentId(),
                document.getFileName(),
                ocrApplied,
                exception
            );
            throw new IllegalStateException("Tika 解析文档失败: " + document.getDocumentId(), exception);
        }
    }

    private Metadata buildMetadata(DocumentForParsing document) {
        Metadata metadata = new Metadata();
        metadata.set(TikaCoreProperties.RESOURCE_NAME_KEY, document.getFileName());
        if (document.getMimeType() != null && !document.getMimeType().isBlank()) {
            metadata.set(Metadata.CONTENT_TYPE, document.getMimeType());
        }
        return metadata;
    }

    private ParseContext buildParseContext(boolean ocrApplied) {
        ParseContext parseContext = new ParseContext();
        parseContext.set(OfficeParserConfig.class, new OfficeParserConfig());

        PDFParserConfig pdfParserConfig = new PDFParserConfig();
        pdfParserConfig.setOcrStrategy(resolvePdfOcrStrategy(ocrApplied));
        parseContext.set(PDFParserConfig.class, pdfParserConfig);

        if (ocrApplied) {
            TesseractOCRConfig ocrConfig = new TesseractOCRConfig();
            ocrConfig.setLanguage(properties.getTesseractLanguage());
            parseContext.set(TesseractOCRConfig.class, ocrConfig);

            TesseractOCRParser ocrParser = new TesseractOCRParser();
            ocrParser.setLanguage(properties.getTesseractLanguage());
            if (properties.getTesseractPath() != null && !properties.getTesseractPath().isBlank()) {
                ocrParser.setTesseractPath(properties.getTesseractPath());
            }
            parseContext.set(TesseractOCRParser.class, ocrParser);
        }

        return parseContext;
    }

    private PDFParserConfig.OCR_STRATEGY resolvePdfOcrStrategy(boolean ocrApplied) {
        if (!ocrApplied) {
            return PDFParserConfig.OCR_STRATEGY.NO_OCR;
        }

        return switch (properties.getPdfOcrStrategy().trim().toLowerCase()) {
            case "ocr_only" -> PDFParserConfig.OCR_STRATEGY.OCR_ONLY;
            case "auto" -> PDFParserConfig.OCR_STRATEGY.AUTO;
            default -> PDFParserConfig.OCR_STRATEGY.OCR_AND_TEXT_EXTRACTION;
        };
    }

    private String resolveParserName(Metadata metadata, AutoDetectParser parser) {
        String parsedBy = metadata.get(TikaCoreProperties.TIKA_PARSED_BY);
        if (parsedBy != null && !parsedBy.isBlank()) {
            return parsedBy;
        }
        return parser.getClass().getName();
    }

    private Map<String, String> toMetadataMap(Metadata metadata) {
        Map<String, String> result = new LinkedHashMap<>();
        Arrays.stream(metadata.names())
            .sorted()
            .forEach(name -> result.put(name, metadata.get(name)));
        return result;
    }
}

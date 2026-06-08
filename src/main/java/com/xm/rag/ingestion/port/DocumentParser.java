package com.xm.rag.ingestion.port;

import com.xm.rag.ingestion.domain.DocumentForParsing;
import com.xm.rag.ingestion.domain.ParsedDocument;
import java.io.InputStream;
import java.util.function.Supplier;

/**
 * 文档解析端口。
 */
public interface DocumentParser {

    /**
     * 解析文档输入流。
     *
     * @param document 文档元信息
     * @param inputStreamSupplier 文档输入流供应器
     * @return 解析结果
     */
    ParsedDocument parse(DocumentForParsing document, Supplier<InputStream> inputStreamSupplier);
}

package com.xm.rag.chunk.port;

import com.xm.rag.chunk.application.ChunkProperties;
import com.xm.rag.chunk.application.ChunkSourceDocument;
import com.xm.rag.chunk.domain.ChunkDocument;
import java.util.List;

/**
 * 切块策略端口。
 */
public interface ChunkStrategy {

    /**
     * 对源文档执行切块。
     *
     * @param sourceDocument 源文档
     * @param properties 切块配置
     * @return 切块结果
     */
    List<ChunkDocument> chunk(ChunkSourceDocument sourceDocument, ChunkProperties properties);
}

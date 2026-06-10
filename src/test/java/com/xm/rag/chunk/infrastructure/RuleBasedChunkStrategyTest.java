package com.xm.rag.chunk.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.xm.rag.chunk.application.ChunkProperties;
import com.xm.rag.chunk.application.ChunkSourceDocument;
import com.xm.rag.chunk.domain.ChunkDocument;
import com.xm.rag.chunk.domain.ChunkType;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 基于规则的切块策略测试。
 */
class RuleBasedChunkStrategyTest {

    /**
     * 验证策略会优先按标题和空行分段，并产出父块与子块。
     */
    @Test
    void shouldSplitByHeadingAndParagraphIntoParentAndChildChunks() {
        ChunkProperties properties = new ChunkProperties();
        properties.setStrategyVersion("chunk-v1");
        properties.setParentChunkMaxCharacters(80);
        properties.setChildChunkMaxCharacters(30);
        properties.setChildChunkOverlapCharacters(5);

        String content = """
            第一章 总则

            这是第一段内容，用于验证切块策略会优先保留标题路径，并按照长度生成父块和子块。

            第二章 细则

            这里是第二段内容，同样需要进入结构优先切块逻辑，以便后续 embedding 阶段直接消费。
            """;

        RuleBasedChunkStrategy strategy = new RuleBasedChunkStrategy();

        List<ChunkDocument> chunks = strategy.chunk(
            new ChunkSourceDocument("tenant-a", "kb-a", "doc-1", "示例文档.pdf", "task-1", "示例文档", content),
            properties
        );

        assertThat(chunks).isNotEmpty();
        assertThat(chunks).anyMatch(chunk -> chunk.getChunkType() == ChunkType.PARENT && "第一章 总则".equals(chunk.getSectionPath()));
        assertThat(chunks).anyMatch(chunk -> chunk.getChunkType() == ChunkType.PARENT && "第二章 细则".equals(chunk.getSectionPath()));
        assertThat(chunks).anyMatch(chunk -> chunk.getChunkType() == ChunkType.CHILD && chunk.getParentChunkId() != null);
        assertThat(chunks).allMatch(chunk -> "示例文档.pdf".equals(chunk.getFileName()));
    }
}

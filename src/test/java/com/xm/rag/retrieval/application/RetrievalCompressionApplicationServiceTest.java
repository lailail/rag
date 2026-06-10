package com.xm.rag.retrieval.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.xm.rag.retrieval.domain.RetrievalCandidate;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 上下文压缩应用服务测试。
 */
class RetrievalCompressionApplicationServiceTest {

    /**
     * 验证压缩服务会输出文档级上下文结果。
     */
    @Test
    void shouldCompressRerankCandidatesIntoDocumentContexts() {
        RetrievalProperties properties = new RetrievalProperties();
        ContextCompressionService compressionService = new ContextCompressionService();
        RetrievalCompressionApplicationService service = new RetrievalCompressionApplicationService(
            compressionService,
            properties
        );

        CompressionResult result = service.compress(new CompressionCommand(
            "query-1",
            "tenant-a",
            "kb-a",
            "session-1",
            "请总结这个问题",
            List.of(
                candidate("chunk-1", "doc-1", 1, "第一章", List.of("lexical"), 18, 0.95D),
                candidate("chunk-2", "doc-1", 2, "第一章", List.of("vector"), 15, 0.90D),
                candidate("chunk-3", "doc-2", 1, "第二章", List.of("lexical"), 12, 0.80D)
            ),
            100
        ));

        assertThat(result.isFallbackUsed()).isFalse();
        assertThat(result.getDocuments()).hasSize(2);
        assertThat(result.getDocuments().get(0).getChunkIds()).containsExactly("chunk-1", "chunk-2");
    }

    /**
     * 验证关闭压缩开关时也会返回基础聚合结果并标记回退。
     */
    @Test
    void shouldReturnFallbackAggregationWhenCompressionDisabled() {
        RetrievalProperties properties = new RetrievalProperties();
        properties.setCompressionEnabled(false);
        ContextCompressionService compressionService = new ContextCompressionService();
        RetrievalCompressionApplicationService service = new RetrievalCompressionApplicationService(
            compressionService,
            properties
        );

        CompressionResult result = service.compress(new CompressionCommand(
            "query-2",
            "tenant-a",
            "kb-a",
            "session-2",
            "请总结另一个问题",
            List.of(candidate("chunk-1", "doc-1", 1, "第一章", List.of("lexical"), 18, 0.95D)),
            20
        ));

        assertThat(result.isFallbackUsed()).isTrue();
        assertThat(result.getDocuments()).hasSize(1);
        assertThat(result.getDocuments().get(0).getDocumentId()).isEqualTo("doc-1");
    }

    /**
     * 构造候选对象。
     *
     * @param chunkId 切块标识
     * @param documentId 文档标识
     * @param chunkOrder 切块顺序
     * @param sectionPath 结构路径
     * @param sources 来源列表
     * @param tokenCount token 数
     * @param rerankScore rerank 分数
     * @return 候选对象
     */
    private RetrievalCandidate candidate(String chunkId,
                                         String documentId,
                                         Integer chunkOrder,
                                         String sectionPath,
                                         List<String> sources,
                                         Integer tokenCount,
                                         Double rerankScore) {
        return new RetrievalCandidate(
            chunkId,
            List.of(chunkId),
            documentId,
            "tenant-a",
            "kb-a",
            "parent-1",
            "CHILD",
            chunkOrder,
            sectionPath,
            chunkId + " 正文内容用于压缩应用服务测试",
            20,
            tokenCount,
            sources,
            null,
            null,
            0.7D,
            rerankScore,
            "chunk-v1",
            "embedding-v1",
            "index-v1"
        );
    }
}

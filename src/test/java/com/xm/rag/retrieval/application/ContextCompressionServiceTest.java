package com.xm.rag.retrieval.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.xm.rag.retrieval.domain.RetrievalCandidate;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 上下文压缩服务测试。
 */
class ContextCompressionServiceTest {

    /**
     * 验证压缩阶段会先按文档聚合并保留引用关系。
     */
    @Test
    void shouldAggregateCandidatesByDocumentAndPreserveReferences() {
        ContextCompressionService service = new ContextCompressionService();

        CompressionResult result = service.compress(List.of(
            candidate("chunk-1", "doc-1", 1, "第一章", List.of("lexical"), 20, 0.95D),
            candidate("chunk-2", "doc-1", 2, "第一章", List.of("vector"), 18, 0.90D),
            candidate("chunk-3", "doc-2", 1, "第二章", List.of("lexical"), 15, 0.80D)
        ), 4, 100, 1);

        assertThat(result.isFallbackUsed()).isFalse();
        assertThat(result.getDocuments()).hasSize(2);
        assertThat(result.getDocuments().get(0).getDocumentId()).isEqualTo("doc-1");
        assertThat(result.getDocuments().get(0).getChunkIds()).containsExactly("chunk-1", "chunk-2");
        assertThat(result.getDocuments().get(0).getSectionPaths()).containsExactly("第一章");
        assertThat(result.getDocuments().get(0).getSources()).containsExactly("lexical", "vector");
    }

    /**
     * 验证压缩阶段会按照 token 预算裁剪结果。
     */
    @Test
    void shouldTrimDocumentsWhenTokenBudgetIsLimited() {
        ContextCompressionService service = new ContextCompressionService();

        CompressionResult result = service.compress(List.of(
            candidate("chunk-1", "doc-1", 1, "第一章", List.of("lexical"), 30, 0.95D),
            candidate("chunk-2", "doc-2", 1, "第二章", List.of("vector"), 30, 0.90D)
        ), 4, 35, 0);

        assertThat(result.getDocuments()).hasSize(2);
        assertThat(result.getTotalTokenCount()).isLessThanOrEqualTo(35);
        assertThat(result.getDocuments().get(1).getContentText()).contains("...");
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
            chunkId + " 正文内容用于压缩阶段验证",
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

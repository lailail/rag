package com.xm.rag.retrieval.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.xm.rag.retrieval.domain.RetrievalCandidate;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 候选整形服务测试。
 */
class CandidateNormalizationServiceTest {

    /**
     * 验证同文档相邻块会被合并，并保留来源关系。
     */
    @Test
    void shouldMergeAdjacentChunksWithinSameDocument() {
        CandidateNormalizationService service = new CandidateNormalizationService();

        List<RetrievalCandidate> results = service.normalize(List.of(
            candidate("chunk-1", "doc-1", 1, "第一章", List.of("lexical"), 0.9D),
            candidate("chunk-2", "doc-1", 2, "第一章", List.of("vector"), 0.8D),
            candidate("chunk-3", "doc-2", 1, "第二章", List.of("lexical"), 0.7D)
        ), 4, 1);

        assertThat(results).hasSize(2);
        assertThat(results.get(0).getDocumentId()).isEqualTo("doc-1");
        assertThat(results.get(0).getChunkIds()).containsExactly("chunk-1", "chunk-2");
        assertThat(results.get(0).getSources()).containsExactly("lexical", "vector");
        assertThat(results.get(0).getContentText()).contains("chunk-1 正文").contains("chunk-2 正文");
    }

    /**
     * 验证单文档候选数量会被限制在配置上限内。
     */
    @Test
    void shouldLimitCandidateCountPerDocument() {
        CandidateNormalizationService service = new CandidateNormalizationService();

        List<RetrievalCandidate> results = service.normalize(List.of(
            candidate("chunk-1", "doc-1", 1, "第一章", List.of("lexical"), 0.9D),
            candidate("chunk-3", "doc-1", 3, "第三章", List.of("lexical"), 0.8D),
            candidate("chunk-5", "doc-1", 5, "第五章", List.of("lexical"), 0.7D)
        ), 2, 0);

        assertThat(results).hasSize(2);
        assertThat(results).extracting(RetrievalCandidate::getChunkId).containsExactly("chunk-1", "chunk-3");
    }

    /**
     * 构造候选对象。
     *
     * @param chunkId 切块标识
     * @param documentId 文档标识
     * @param chunkOrder 切块顺序
     * @param sectionPath 结构路径
     * @param sources 来源列表
     * @param rrfScore RRF 分数
     * @return 候选对象
     */
    private RetrievalCandidate candidate(String chunkId,
                                         String documentId,
                                         Integer chunkOrder,
                                         String sectionPath,
                                         List<String> sources,
                                         Double rrfScore) {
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
            chunkId + " 正文",
            10,
            10,
            sources,
            null,
            null,
            rrfScore,
            null,
            "chunk-v1",
            "embedding-v1",
            "index-v1"
        );
    }
}

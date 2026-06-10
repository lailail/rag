package com.xm.rag.retrieval.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.xm.rag.retrieval.domain.RetrievalCandidate;
import com.xm.rag.retrieval.port.RerankProvider;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * rerank 应用服务测试。
 */
class RetrievalRerankApplicationServiceTest {

    /**
     * 验证 rerank 成功时会先整形再调用 Provider。
     */
    @Test
    void shouldNormalizeCandidatesThenRerank() {
        CandidateNormalizationService normalizationService = new CandidateNormalizationService();
        RerankProvider rerankProvider = mock(RerankProvider.class);
        RetrievalProperties properties = new RetrievalProperties();
        RetrievalRerankApplicationService service = new RetrievalRerankApplicationService(
            normalizationService,
            rerankProvider,
            properties
        );

        when(rerankProvider.providerName()).thenReturn("mock-reranker");
        when(rerankProvider.rerank(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq(10))).thenAnswer(invocation -> {
            RerankCommand command = invocation.getArgument(0);
            RetrievalCandidate candidate = command.getCandidates().get(0);
            candidate.setRerankScore(0.95D);
            return List.of(candidate);
        });

        RerankResult result = service.rerank(new RerankCommand(
            "query-1",
            "tenant-a",
            "kb-a",
            "session-1",
            "请解释风险提示",
            List.of(
                candidate("chunk-1", "doc-1", 1, "第一章", List.of("lexical"), 0.9D),
                candidate("chunk-2", "doc-1", 2, "第一章", List.of("vector"), 0.8D),
                candidate("chunk-3", "doc-2", 1, "第二章", List.of("lexical"), 0.7D)
            )
        ));

        assertThat(result.isFallbackUsed()).isFalse();
        assertThat(result.getProvider()).isEqualTo("mock-reranker");
        assertThat(result.getCandidates()).hasSize(1);
        assertThat(result.getCandidates().get(0).getChunkIds()).containsExactly("chunk-1", "chunk-2");
        assertThat(result.getCandidates().get(0).getRerankScore()).isEqualTo(0.95D);
    }

    /**
     * 验证 Provider 失败时会回退到 RRF 排序结果。
     */
    @Test
    void shouldFallbackToRrfOrderWhenProviderThrowsException() {
        CandidateNormalizationService normalizationService = new CandidateNormalizationService();
        RerankProvider rerankProvider = mock(RerankProvider.class);
        RetrievalProperties properties = new RetrievalProperties();
        RetrievalRerankApplicationService service = new RetrievalRerankApplicationService(
            normalizationService,
            rerankProvider,
            properties
        );

        when(rerankProvider.providerName()).thenReturn("mock-reranker");
        when(rerankProvider.rerank(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq(10)))
            .thenThrow(new IllegalStateException("rerank unavailable"));

        RerankResult result = service.rerank(new RerankCommand(
            "query-2",
            "tenant-a",
            "kb-a",
            "session-2",
            "请解释审计意见",
            List.of(
                candidate("chunk-1", "doc-1", 1, "第一章", List.of("lexical"), 0.8D),
                candidate("chunk-2", "doc-2", 1, "第二章", List.of("vector"), 0.9D)
            )
        ));

        assertThat(result.isFallbackUsed()).isTrue();
        assertThat(result.getProvider()).isEqualTo("mock-reranker");
        assertThat(result.getCandidates()).extracting(RetrievalCandidate::getChunkId).containsExactly("chunk-2", "chunk-1");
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

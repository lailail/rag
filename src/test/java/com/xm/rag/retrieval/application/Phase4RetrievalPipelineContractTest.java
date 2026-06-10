package com.xm.rag.retrieval.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xm.rag.embedding.application.EmbeddingProperties;
import com.xm.rag.embedding.port.EmbeddingProvider;
import com.xm.rag.retrieval.domain.RetrievalCandidate;
import com.xm.rag.retrieval.domain.RetrievalFilter;
import com.xm.rag.retrieval.port.ChunkRecallRepository;
import com.xm.rag.retrieval.port.QueryRewriteProvider;
import com.xm.rag.retrieval.port.RerankProvider;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Phase 4 检索主链路边界测试。
 */
class Phase4RetrievalPipelineContractTest {

    /**
     * 验证 Query Rewrite、Recall、Rerank、Compression 可以围绕同一份 fileName 过滤条件完成主链路编排。
     */
    @Test
    void shouldExecuteRewriteRecallRerankAndCompressionWithFileNameFilter() {
        RetrievalProperties retrievalProperties = new RetrievalProperties();
        QueryRewriteProvider queryRewriteProvider = mock(QueryRewriteProvider.class);
        QueryRewriteApplicationService queryRewriteService = new QueryRewriteApplicationService(queryRewriteProvider, retrievalProperties);

        ChunkRecallRepository chunkRecallRepository = mock(ChunkRecallRepository.class);
        EmbeddingProvider embeddingProvider = mock(EmbeddingProvider.class);
        EmbeddingProperties embeddingProperties = new EmbeddingProperties();
        embeddingProperties.setModel("text-embedding-v4");
        embeddingProperties.setDimensions(1024);
        RetrievalRecallApplicationService recallService = new RetrievalRecallApplicationService(
            chunkRecallRepository,
            embeddingProvider,
            embeddingProperties,
            retrievalProperties,
            new RrfFusionService()
        );

        RerankProvider rerankProvider = mock(RerankProvider.class);
        when(rerankProvider.providerName()).thenReturn("mock-rerank");
        RetrievalRerankApplicationService rerankService = new RetrievalRerankApplicationService(
            new CandidateNormalizationService(),
            rerankProvider,
            retrievalProperties
        );

        RetrievalCompressionApplicationService compressionService = new RetrievalCompressionApplicationService(
            new ContextCompressionService(),
            retrievalProperties
        );

        QueryRewriteCommand rewriteCommand = new QueryRewriteCommand(
            "query-1",
            "tenant-a",
            "kb-a",
            "session-1",
            "帮我总结《制度A.pdf》里的风险提示",
            List.of("上一轮正在看制度A"),
            "用户正在核对制度A的风险条款",
            new RetrievalFilter("tenant-a", "kb-a", List.of(), List.of("制度A.pdf"), List.of())
        );
        when(queryRewriteProvider.providerName()).thenReturn("mock-rewrite");
        when(queryRewriteProvider.rewrite(rewriteCommand)).thenReturn(new QueryRewriteResult(
            "制度A 风险提示",
            new RetrievalFilter("ignored-tenant", "ignored-kb", List.of(), List.of("制度A.pdf"), List.of("第一章")),
            false,
            "mock-rewrite"
        ));

        QueryRewriteResult rewriteResult = queryRewriteService.rewrite(rewriteCommand);
        assertThat(rewriteResult.getFilters().getTenantId()).isEqualTo("tenant-a");
        assertThat(rewriteResult.getFilters().getKbId()).isEqualTo("kb-a");
        assertThat(rewriteResult.getFilters().getFileNames()).containsExactly("制度A.pdf");
        assertThat(rewriteResult.getFilters().getSectionPaths()).containsExactly("第一章");

        RecallCommand recallCommand = new RecallCommand(
            rewriteCommand.getQueryId(),
            rewriteCommand.getTenantId(),
            rewriteCommand.getKbId(),
            rewriteCommand.getSessionId(),
            rewriteCommand.getQuestion(),
            rewriteResult.getSearchQuery(),
            rewriteResult.getFilters()
        );

        when(chunkRecallRepository.lexicalRecall(any(RecallCommand.class), eq(30))).thenAnswer(invocation -> {
            RecallCommand command = invocation.getArgument(0);
            assertThat(command.getFilters().getFileNames()).containsExactly("制度A.pdf");
            return List.of(candidate("chunk-1", "doc-1", 1, "第一章", List.of("lexical"), 0.91D, null));
        });
        when(embeddingProvider.embedDocuments(any())).thenReturn(List.of(List.of(0.1D, 0.2D)));
        when(chunkRecallRepository.vectorRecall(any(RecallCommand.class), eq(List.of(0.1D, 0.2D)), eq(30))).thenAnswer(invocation -> {
            RecallCommand command = invocation.getArgument(0);
            assertThat(command.getFilters().getFileNames()).containsExactly("制度A.pdf");
            return List.of(candidate("chunk-2", "doc-1", 2, "第一章", List.of("vector"), null, 0.92D));
        });

        RecallResult recallResult = recallService.recall(recallCommand);
        assertThat(recallResult.getCandidates()).hasSize(2);
        assertThat(recallResult.getCandidates()).extracting(RetrievalCandidate::getChunkId)
            .containsExactly("chunk-1", "chunk-2");

        when(rerankProvider.rerank(any(RerankCommand.class), eq(10))).thenAnswer(invocation -> {
            RerankCommand command = invocation.getArgument(0);
            RetrievalCandidate mergedCandidate = command.getCandidates().get(0);
            mergedCandidate.setRerankScore(0.97D);
            return List.of(mergedCandidate);
        });

        RerankResult rerankResult = rerankService.rerank(new RerankCommand(
            rewriteCommand.getQueryId(),
            rewriteCommand.getTenantId(),
            rewriteCommand.getKbId(),
            rewriteCommand.getSessionId(),
            rewriteCommand.getQuestion(),
            recallResult.getCandidates()
        ));
        assertThat(rerankResult.isFallbackUsed()).isFalse();
        assertThat(rerankResult.getCandidates()).hasSize(1);
        assertThat(rerankResult.getCandidates().get(0).getChunkIds()).containsExactly("chunk-1", "chunk-2");
        assertThat(rerankResult.getCandidates().get(0).getRerankScore()).isEqualTo(0.97D);

        CompressionResult compressionResult = compressionService.compress(new CompressionCommand(
            rewriteCommand.getQueryId(),
            rewriteCommand.getTenantId(),
            rewriteCommand.getKbId(),
            rewriteCommand.getSessionId(),
            rewriteCommand.getQuestion(),
            rerankResult.getCandidates(),
            200
        ));
        assertThat(compressionResult.isFallbackUsed()).isFalse();
        assertThat(compressionResult.getDocuments()).hasSize(1);
        assertThat(compressionResult.getDocuments().get(0).getDocumentId()).isEqualTo("doc-1");
        assertThat(compressionResult.getDocuments().get(0).getChunkIds()).containsExactly("chunk-1", "chunk-2");

        verify(chunkRecallRepository).lexicalRecall(any(RecallCommand.class), eq(30));
        verify(chunkRecallRepository).vectorRecall(any(RecallCommand.class), eq(List.of(0.1D, 0.2D)), eq(30));
    }

    /**
     * 构造检索候选对象。
     *
     * @param chunkId 切块标识
     * @param documentId 文档标识
     * @param chunkOrder 切块顺序
     * @param sectionPath 结构路径
     * @param sources 来源列表
     * @param lexicalScore lexical 分数
     * @param vectorScore vector 分数
     * @return 候选对象
     */
    private RetrievalCandidate candidate(String chunkId,
                                         String documentId,
                                         Integer chunkOrder,
                                         String sectionPath,
                                         List<String> sources,
                                         Double lexicalScore,
                                         Double vectorScore) {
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
            chunkId + " 正文内容",
            16,
            16,
            sources,
            lexicalScore,
            vectorScore,
            null,
            null,
            "chunk-v1",
            "embedding-v1",
            "index-v1"
        );
    }
}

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
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 混合召回应用服务测试。
 */
class RetrievalRecallApplicationServiceTest {

    /**
     * 验证双路召回结果会通过 RRF 融合输出统一候选。
     */
    @Test
    void shouldRecallByLexicalAndVectorThenFuseByRrf() {
        ChunkRecallRepository repository = mock(ChunkRecallRepository.class);
        EmbeddingProvider embeddingProvider = mock(EmbeddingProvider.class);
        EmbeddingProperties embeddingProperties = new EmbeddingProperties();
        embeddingProperties.setModel("text-embedding-v4");
        embeddingProperties.setDimensions(1024);
        RetrievalProperties retrievalProperties = new RetrievalProperties();
        RrfFusionService rrfFusionService = new RrfFusionService();

        RecallCommand command = new RecallCommand(
            "query-1",
            "tenant-a",
            "kb-a",
            "session-1",
            "这个文档里如何描述风险提示",
            "annual report 风险提示",
            new RetrievalFilter("tenant-a", "kb-a", List.of("doc-1"), List.of(), List.of())
        );

        when(repository.lexicalRecall(command, 30)).thenReturn(List.of(
            lexicalCandidate("chunk-1", "doc-1", 10D),
            lexicalCandidate("chunk-2", "doc-1", 9D)
        ));
        when(embeddingProvider.embedDocuments(any())).thenReturn(List.of(List.of(0.1D, 0.2D)));
        when(repository.vectorRecall(eq(command), eq(List.of(0.1D, 0.2D)), eq(30))).thenReturn(List.of(
            vectorCandidate("chunk-2", "doc-1", 10D),
            vectorCandidate("chunk-3", "doc-2", 9D)
        ));

        RetrievalRecallApplicationService service = new RetrievalRecallApplicationService(
            repository,
            embeddingProvider,
            embeddingProperties,
            retrievalProperties,
            rrfFusionService
        );

        RecallResult result = service.recall(command);

        assertThat(result.isLexicalUsed()).isTrue();
        assertThat(result.isVectorUsed()).isTrue();
        assertThat(result.getCandidates()).hasSize(3);
        assertThat(result.getCandidates().get(0).getChunkId()).isEqualTo("chunk-2");
        assertThat(result.getCandidates().get(0).getSources()).containsExactly("lexical", "vector");
        assertThat(result.getCandidates().get(0).getRrfScore()).isNotNull();
        verify(repository).lexicalRecall(command, 30);
        verify(repository).vectorRecall(command, List.of(0.1D, 0.2D), 30);
    }

    /**
     * 验证 vector 召回失败时会自动降级到 lexical 单路召回。
     */
    @Test
    void shouldFallbackToLexicalRouteWhenVectorRecallFails() {
        ChunkRecallRepository repository = mock(ChunkRecallRepository.class);
        EmbeddingProvider embeddingProvider = mock(EmbeddingProvider.class);
        EmbeddingProperties embeddingProperties = new EmbeddingProperties();
        embeddingProperties.setModel("text-embedding-v4");
        embeddingProperties.setDimensions(1024);
        RetrievalProperties retrievalProperties = new RetrievalProperties();
        RrfFusionService rrfFusionService = new RrfFusionService();

        RecallCommand command = new RecallCommand(
            "query-2",
            "tenant-a",
            "kb-a",
            "session-2",
            "请查询审计意见",
            "审计意见",
            new RetrievalFilter("tenant-a", "kb-a", List.of(), List.of(), List.of())
        );

        when(repository.lexicalRecall(command, 30)).thenReturn(List.of(
            lexicalCandidate("chunk-1", "doc-1", 10D)
        ));
        when(embeddingProvider.embedDocuments(any())).thenThrow(new IllegalStateException("embedding unavailable"));

        RetrievalRecallApplicationService service = new RetrievalRecallApplicationService(
            repository,
            embeddingProvider,
            embeddingProperties,
            retrievalProperties,
            rrfFusionService
        );

        RecallResult result = service.recall(command);

        assertThat(result.isLexicalUsed()).isTrue();
        assertThat(result.isVectorUsed()).isFalse();
        assertThat(result.getCandidates()).extracting(RetrievalCandidate::getChunkId).containsExactly("chunk-1");
    }

    /**
     * 构造 lexical 候选。
     *
     * @param chunkId 切块标识
     * @param documentId 文档标识
     * @param score 分数
     * @return 候选对象
     */
    private RetrievalCandidate lexicalCandidate(String chunkId, String documentId, Double score) {
        return new RetrievalCandidate(
            chunkId,
            List.of(chunkId),
            documentId,
            "tenant-a",
            "kb-a",
            "parent-1",
            "CHILD",
            1,
            "第一章",
            "正文内容",
            4,
            4,
            List.of("lexical"),
            score,
            null,
            null,
            null,
            "chunk-v1",
            "embedding-v1",
            "index-v1"
        );
    }

    /**
     * 构造 vector 候选。
     *
     * @param chunkId 切块标识
     * @param documentId 文档标识
     * @param score 分数
     * @return 候选对象
     */
    private RetrievalCandidate vectorCandidate(String chunkId, String documentId, Double score) {
        return new RetrievalCandidate(
            chunkId,
            List.of(chunkId),
            documentId,
            "tenant-a",
            "kb-a",
            "parent-1",
            "CHILD",
            1,
            "第一章",
            "正文内容",
            4,
            4,
            List.of("vector"),
            null,
            score,
            null,
            null,
            "chunk-v1",
            "embedding-v1",
            "index-v1"
        );
    }
}

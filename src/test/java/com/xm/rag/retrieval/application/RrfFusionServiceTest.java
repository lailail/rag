package com.xm.rag.retrieval.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.xm.rag.retrieval.domain.RetrievalCandidate;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * RRF 融合服务测试。
 */
class RrfFusionServiceTest {

    /**
     * 验证同时命中双路的候选会获得更高的融合排序。
     */
    @Test
    void shouldRankCandidateHigherWhenItAppearsInBothRoutes() {
        RrfFusionService service = new RrfFusionService();

        List<RetrievalCandidate> results = service.fuse(
            List.of(candidate("chunk-1", "doc-1", List.of("lexical"), 10D, null), candidate("chunk-2", "doc-1", List.of("lexical"), 9D, null)),
            List.of(candidate("chunk-2", "doc-1", List.of("vector"), null, 10D), candidate("chunk-3", "doc-2", List.of("vector"), null, 9D)),
            60,
            10
        );

        assertThat(results).hasSize(3);
        assertThat(results.get(0).getChunkId()).isEqualTo("chunk-2");
        assertThat(results.get(0).getSources()).containsExactly("lexical", "vector");
        assertThat(results.get(0).getRrfScore()).isGreaterThan(results.get(1).getRrfScore());
    }

    /**
     * 构造候选对象。
     *
     * @param chunkId 切块标识
     * @param documentId 文档标识
     * @param sources 来源列表
     * @param lexicalScore lexical 分数
     * @param vectorScore vector 分数
     * @return 候选对象
     */
    private RetrievalCandidate candidate(String chunkId,
                                         String documentId,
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
            1,
            "第一章",
            "正文内容",
            4,
            4,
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

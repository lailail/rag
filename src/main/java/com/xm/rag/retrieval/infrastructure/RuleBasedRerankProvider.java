package com.xm.rag.retrieval.infrastructure;

import com.xm.rag.retrieval.application.RerankCommand;
import com.xm.rag.retrieval.domain.RetrievalCandidate;
import com.xm.rag.retrieval.port.RerankProvider;
import java.util.Comparator;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 基于规则打分的默认 rerank Provider。
 */
@Component
@ConditionalOnProperty(prefix = "rag.retrieval", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RuleBasedRerankProvider implements RerankProvider {

    @Override
    public List<RetrievalCandidate> rerank(RerankCommand command, int topK) {
        return command.getCandidates().stream()
            .map(this::copyAndScore)
            .sorted(Comparator.comparing(RetrievalCandidate::getRerankScore, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(RetrievalCandidate::getRrfScore, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(RetrievalCandidate::getChunkId, Comparator.nullsLast(String::compareTo)))
            .limit(Math.max(topK, 0))
            .toList();
    }

    @Override
    public String providerName() {
        return "rule-based";
    }

    /**
     * 复制候选并计算规则分数。
     *
     * @param candidate 原始候选
     * @return 带 rerank 分数的候选
     */
    private RetrievalCandidate copyAndScore(RetrievalCandidate candidate) {
        double score = safeValue(candidate.getRrfScore()) * 0.6D
            + safeValue(candidate.getLexicalScore()) * 0.15D
            + safeValue(candidate.getVectorScore()) * 0.15D
            + Math.min(candidate.getChunkIds() == null ? 1 : candidate.getChunkIds().size(), 3) * 0.05D
            + Math.min(candidate.getContentLength() == null ? 0 : candidate.getContentLength(), 600) / 6000D;

        return new RetrievalCandidate(
            candidate.getChunkId(),
            candidate.getChunkIds(),
            candidate.getDocumentId(),
            candidate.getTenantId(),
            candidate.getKbId(),
            candidate.getParentChunkId(),
            candidate.getChunkType(),
            candidate.getChunkOrder(),
            candidate.getSectionPath(),
            candidate.getFileName(),
            candidate.getContentText(),
            candidate.getContentLength(),
            candidate.getTokenCount(),
            candidate.getSources(),
            candidate.getLexicalScore(),
            candidate.getVectorScore(),
            candidate.getRrfScore(),
            score,
            candidate.getChunkStrategyVersion(),
            candidate.getEmbeddingVersion(),
            candidate.getIndexVersion()
        );
    }

    /**
     * 安全读取分值。
     *
     * @param value 原始分值
     * @return 可计算分值
     */
    private double safeValue(Double value) {
        return value == null ? 0D : value;
    }
}

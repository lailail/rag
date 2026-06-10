package com.xm.rag.retrieval.application;

import com.xm.rag.retrieval.domain.RetrievalCandidate;
import com.xm.rag.retrieval.port.RerankProvider;
import java.util.Comparator;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * rerank 应用服务。
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "rag.retrieval", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RetrievalRerankApplicationService {

    private final CandidateNormalizationService candidateNormalizationService;
    private final RerankProvider rerankProvider;
    private final RetrievalProperties retrievalProperties;

    /**
     * 构造 rerank 应用服务。
     *
     * @param candidateNormalizationService 候选整形服务
     * @param rerankProvider rerank Provider
     * @param retrievalProperties 检索配置
     */
    public RetrievalRerankApplicationService(CandidateNormalizationService candidateNormalizationService,
                                             RerankProvider rerankProvider,
                                             RetrievalProperties retrievalProperties) {
        this.candidateNormalizationService = candidateNormalizationService;
        this.rerankProvider = rerankProvider;
        this.retrievalProperties = retrievalProperties;
    }

    /**
     * 执行候选整形与 rerank。
     *
     * @param command rerank 命令
     * @return rerank 结果
     */
    public RerankResult rerank(RerankCommand command) {
        log.info("开始执行 rerank tenantId={} kbId={} sessionId={} queryId={} candidateCount={} rerankEnabled={} provider={}",
            command.getTenantId(),
            command.getKbId(),
            command.getSessionId(),
            command.getQueryId(),
            command.getCandidates() == null ? 0 : command.getCandidates().size(),
            retrievalProperties.isRerankEnabled(),
            rerankProvider.providerName()
        );

        List<RetrievalCandidate> normalizedCandidates = candidateNormalizationService.normalize(
            command.getCandidates(),
            retrievalProperties.getMaxChunksPerDocument(),
            retrievalProperties.getAdjacentChunkWindow()
        );

        if (!retrievalProperties.isRerankEnabled()) {
            List<RetrievalCandidate> fallbackCandidates = fallbackCandidates(normalizedCandidates);
            log.info("rerank 已关闭，直接返回整形结果 tenantId={} kbId={} sessionId={} queryId={} normalizedCount={} resultCount={}",
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                command.getQueryId(),
                normalizedCandidates.size(),
                fallbackCandidates.size()
            );
            return new RerankResult(fallbackCandidates, true, "rerank-disabled");
        }

        try {
            List<RetrievalCandidate> rerankedCandidates = rerankProvider.rerank(
                new RerankCommand(
                    command.getQueryId(),
                    command.getTenantId(),
                    command.getKbId(),
                    command.getSessionId(),
                    command.getQuestion(),
                    normalizedCandidates
                ),
                retrievalProperties.getRerankResultTopK()
            );
            log.info("rerank 执行完成 tenantId={} kbId={} sessionId={} queryId={} normalizedCount={} resultCount={} provider={}",
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                command.getQueryId(),
                normalizedCandidates.size(),
                rerankedCandidates.size(),
                rerankProvider.providerName()
            );
            return new RerankResult(rerankedCandidates, false, rerankProvider.providerName());
        } catch (Exception exception) {
            List<RetrievalCandidate> fallbackCandidates = fallbackCandidates(normalizedCandidates);
            log.warn("rerank 执行失败，回退到 RRF 排序结果 tenantId={} kbId={} sessionId={} queryId={} normalizedCount={} resultCount={} provider={} reason={}",
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                command.getQueryId(),
                normalizedCandidates.size(),
                fallbackCandidates.size(),
                rerankProvider.providerName(),
                exception.getMessage(),
                exception
            );
            return new RerankResult(fallbackCandidates, true, rerankProvider.providerName());
        }
    }

    /**
     * 构造回退结果。
     *
     * @param normalizedCandidates 已整形候选
     * @return 回退候选
     */
    private List<RetrievalCandidate> fallbackCandidates(List<RetrievalCandidate> normalizedCandidates) {
        return normalizedCandidates.stream()
            .sorted(Comparator.comparing(RetrievalCandidate::getRrfScore, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(RetrievalCandidate::getChunkId, Comparator.nullsLast(String::compareTo)))
            .limit(retrievalProperties.getRerankResultTopK())
            .toList();
    }
}

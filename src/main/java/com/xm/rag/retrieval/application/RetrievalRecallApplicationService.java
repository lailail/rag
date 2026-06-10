package com.xm.rag.retrieval.application;

import com.xm.rag.embedding.application.EmbeddingProperties;
import com.xm.rag.embedding.application.EmbeddingRequest;
import com.xm.rag.embedding.port.EmbeddingProvider;
import com.xm.rag.retrieval.domain.RetrievalCandidate;
import com.xm.rag.retrieval.port.ChunkRecallRepository;
import java.util.Collections;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 混合召回应用服务。
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "rag.retrieval", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RetrievalRecallApplicationService {

    private final ChunkRecallRepository chunkRecallRepository;
    private final EmbeddingProvider embeddingProvider;
    private final EmbeddingProperties embeddingProperties;
    private final RetrievalProperties retrievalProperties;
    private final RrfFusionService rrfFusionService;

    /**
     * 构造混合召回应用服务。
     *
     * @param chunkRecallRepository ES 召回仓储
     * @param embeddingProvider 查询向量化 Provider
     * @param embeddingProperties 向量化配置
     * @param retrievalProperties 检索配置
     * @param rrfFusionService RRF 融合服务
     */
    public RetrievalRecallApplicationService(ChunkRecallRepository chunkRecallRepository,
                                             EmbeddingProvider embeddingProvider,
                                             EmbeddingProperties embeddingProperties,
                                             RetrievalProperties retrievalProperties,
                                             RrfFusionService rrfFusionService) {
        this.chunkRecallRepository = chunkRecallRepository;
        this.embeddingProvider = embeddingProvider;
        this.embeddingProperties = embeddingProperties;
        this.retrievalProperties = retrievalProperties;
        this.rrfFusionService = rrfFusionService;
    }

    /**
     * 执行 lexical / vector 双路召回并做 RRF 融合。
     *
     * @param command 召回命令
     * @return 混合召回结果
     */
    public RecallResult recall(RecallCommand command) {
        log.info("开始执行混合召回 tenantId={} kbId={} sessionId={} queryId={} lexicalEnabled={} vectorEnabled={} lexicalTopK={} vectorTopK={}",
            command.getTenantId(),
            command.getKbId(),
            command.getSessionId(),
            command.getQueryId(),
            retrievalProperties.isLexicalEnabled(),
            retrievalProperties.isVectorEnabled(),
            retrievalProperties.getLexicalTopK(),
            retrievalProperties.getVectorTopK()
        );

        List<RetrievalCandidate> lexicalCandidates = Collections.emptyList();
        List<RetrievalCandidate> vectorCandidates = Collections.emptyList();
        boolean lexicalUsed = false;
        boolean vectorUsed = false;

        if (retrievalProperties.isLexicalEnabled()) {
            try {
                lexicalCandidates = chunkRecallRepository.lexicalRecall(command, retrievalProperties.getLexicalTopK());
                lexicalUsed = true;
            } catch (Exception exception) {
                log.warn("Lexical 召回失败，准备执行单路降级 tenantId={} kbId={} sessionId={} queryId={} reason={}",
                    command.getTenantId(),
                    command.getKbId(),
                    command.getSessionId(),
                    command.getQueryId(),
                    exception.getMessage(),
                    exception
                );
            }
        }

        if (retrievalProperties.isVectorEnabled()) {
            try {
                List<Double> queryVector = buildQueryVector(command);
                vectorCandidates = chunkRecallRepository.vectorRecall(command, queryVector, retrievalProperties.getVectorTopK());
                vectorUsed = true;
            } catch (Exception exception) {
                log.warn("Vector 召回失败，准备执行单路降级 tenantId={} kbId={} sessionId={} queryId={} reason={}",
                    command.getTenantId(),
                    command.getKbId(),
                    command.getSessionId(),
                    command.getQueryId(),
                    exception.getMessage(),
                    exception
                );
            }
        }

        List<RetrievalCandidate> fusedCandidates = rrfFusionService.fuse(
            lexicalCandidates,
            vectorCandidates,
            retrievalProperties.getRrfK(),
            retrievalProperties.getRerankCandidateTopK()
        );

        log.info(
            "混合召回执行完成 tenantId={} kbId={} sessionId={} queryId={} lexicalUsed={} vectorUsed={} lexicalCount={} vectorCount={} fusedCount={} rrfK={}",
            command.getTenantId(),
            command.getKbId(),
            command.getSessionId(),
            command.getQueryId(),
            lexicalUsed,
            vectorUsed,
            lexicalCandidates.size(),
            vectorCandidates.size(),
            fusedCandidates.size(),
            retrievalProperties.getRrfK()
        );

        return new RecallResult(fusedCandidates, lexicalUsed, vectorUsed);
    }

    /**
     * 构造查询向量。
     *
     * @param command 召回命令
     * @return 查询向量
     */
    private List<Double> buildQueryVector(RecallCommand command) {
        List<List<Double>> vectors = embeddingProvider.embedDocuments(new EmbeddingRequest(
            List.of(command.getSearchQuery()),
            embeddingProperties.getModel(),
            embeddingProperties.getDimensions()
        ));
        if (vectors == null || vectors.isEmpty() || vectors.get(0) == null || vectors.get(0).isEmpty()) {
            throw new IllegalStateException("查询向量结果为空");
        }
        return vectors.get(0);
    }
}

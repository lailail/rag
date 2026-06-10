package com.xm.rag.query.application;

import com.xm.rag.answer.application.AnswerApplicationService;
import com.xm.rag.answer.application.AnswerCommand;
import com.xm.rag.answer.application.AnswerResult;
import com.xm.rag.retrieval.application.CompressionCommand;
import com.xm.rag.retrieval.application.CompressionResult;
import com.xm.rag.retrieval.application.QueryRewriteApplicationService;
import com.xm.rag.retrieval.application.QueryRewriteCommand;
import com.xm.rag.retrieval.application.QueryRewriteResult;
import com.xm.rag.retrieval.application.RecallCommand;
import com.xm.rag.retrieval.application.RecallResult;
import com.xm.rag.retrieval.application.RerankCommand;
import com.xm.rag.retrieval.application.RerankResult;
import com.xm.rag.retrieval.application.RetrievalCompressionApplicationService;
import com.xm.rag.retrieval.application.RetrievalProperties;
import com.xm.rag.retrieval.application.RetrievalRecallApplicationService;
import com.xm.rag.retrieval.application.RetrievalRerankApplicationService;
import com.xm.rag.session.application.SessionContextApplicationService;
import com.xm.rag.session.application.SessionContextCommand;
import com.xm.rag.session.application.SessionContextResult;
import com.xm.rag.session.application.SessionTurnCommand;
import com.xm.rag.session.application.SessionTurnResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * RAG 统一查询编排服务。
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "rag.query", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RagQueryApplicationService {

    /**
     * 会话上下文服务。
     */
    private final SessionContextApplicationService sessionContextApplicationService;

    /**
     * Query Rewrite 服务。
     */
    private final QueryRewriteApplicationService queryRewriteApplicationService;

    /**
     * 混合召回服务。
     */
    private final RetrievalRecallApplicationService retrievalRecallApplicationService;

    /**
     * rerank 服务。
     */
    private final RetrievalRerankApplicationService retrievalRerankApplicationService;

    /**
     * 上下文压缩服务。
     */
    private final RetrievalCompressionApplicationService retrievalCompressionApplicationService;

    /**
     * 问答服务。
     */
    private final AnswerApplicationService answerApplicationService;

    /**
     * 检索配置。
     */
    private final RetrievalProperties retrievalProperties;

    /**
     * 指标记录器。
     */
    private final RagMetricsRecorder ragMetricsRecorder;

    /**
     * 构造统一查询编排服务。
     *
     * @param sessionContextApplicationService 会话上下文服务
     * @param queryRewriteApplicationService Query Rewrite 服务
     * @param retrievalRecallApplicationService 混合召回服务
     * @param retrievalRerankApplicationService rerank 服务
     * @param retrievalCompressionApplicationService 上下文压缩服务
     * @param answerApplicationService 问答服务
     * @param retrievalProperties 检索配置
     * @param ragMetricsRecorder 指标记录器
     */
    public RagQueryApplicationService(SessionContextApplicationService sessionContextApplicationService,
                                      QueryRewriteApplicationService queryRewriteApplicationService,
                                      RetrievalRecallApplicationService retrievalRecallApplicationService,
                                      RetrievalRerankApplicationService retrievalRerankApplicationService,
                                      RetrievalCompressionApplicationService retrievalCompressionApplicationService,
                                      AnswerApplicationService answerApplicationService,
                                      RetrievalProperties retrievalProperties,
                                      RagMetricsRecorder ragMetricsRecorder) {
        this.sessionContextApplicationService = sessionContextApplicationService;
        this.queryRewriteApplicationService = queryRewriteApplicationService;
        this.retrievalRecallApplicationService = retrievalRecallApplicationService;
        this.retrievalRerankApplicationService = retrievalRerankApplicationService;
        this.retrievalCompressionApplicationService = retrievalCompressionApplicationService;
        this.answerApplicationService = answerApplicationService;
        this.retrievalProperties = retrievalProperties;
        this.ragMetricsRecorder = ragMetricsRecorder;
    }

    /**
     * 执行完整 RAG 查询主链路。
     *
     * @param command 查询命令
     * @param traceId 追踪标识
     * @return 查询结果
     */
    public RagQueryResult query(RagQueryCommand command, String traceId) {
        long totalStart = System.nanoTime();
        ragMetricsRecorder.recordQueryTotal();
        log.info("开始执行统一查询链路 traceId={} tenantId={} kbId={} sessionId={} queryId={} question={}",
            traceId,
            command.getTenantId(),
            command.getKbId(),
            command.getSessionId(),
            command.getQueryId(),
            command.getQuestion()
        );

        try {
            long sessionStart = System.nanoTime();
            SessionContextResult sessionContext = sessionContextApplicationService.loadContext(new SessionContextCommand(
                command.getQueryId(),
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                command.getQuestion()
            ));
            long sessionLatencyMs = elapsedMillis(sessionStart);
            ragMetricsRecorder.recordLatency("rag_session_latency_ms", sessionLatencyMs);

            long rewriteStart = System.nanoTime();
            QueryRewriteResult rewriteResult = queryRewriteApplicationService.rewrite(new QueryRewriteCommand(
                command.getQueryId(),
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                command.getQuestion(),
                sessionContext.getRecentMessages(),
                sessionContext.getConversationSummary(),
                command.getExplicitFilters()
            ));
            long rewriteLatencyMs = elapsedMillis(rewriteStart);
            ragMetricsRecorder.recordLatency("rag_rewrite_latency_ms", rewriteLatencyMs);

            long recallStart = System.nanoTime();
            RecallResult recallResult = retrievalRecallApplicationService.recall(new RecallCommand(
                command.getQueryId(),
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                command.getQuestion(),
                rewriteResult.getSearchQuery(),
                rewriteResult.getFilters()
            ));
            long recallLatencyMs = elapsedMillis(recallStart);
            ragMetricsRecorder.recordLatency("rag_recall_latency_ms", recallLatencyMs);
            ragMetricsRecorder.recordGaugeValue("rag_es_recall_candidate_count", recallResult.getCandidates().size());

            long rerankStart = System.nanoTime();
            RerankResult rerankResult = retrievalRerankApplicationService.rerank(new RerankCommand(
                command.getQueryId(),
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                command.getQuestion(),
                recallResult.getCandidates()
            ));
            long rerankLatencyMs = elapsedMillis(rerankStart);
            ragMetricsRecorder.recordLatency("rag_rerank_latency_ms", rerankLatencyMs);
            ragMetricsRecorder.recordGaugeValue("rag_rerank_candidate_count", rerankResult.getCandidates().size());

            long compressionStart = System.nanoTime();
            CompressionResult compressionResult = retrievalCompressionApplicationService.compress(new CompressionCommand(
                command.getQueryId(),
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                command.getQuestion(),
                rerankResult.getCandidates(),
                retrievalProperties.getContextTokenBudget()
            ));
            long compressionLatencyMs = elapsedMillis(compressionStart);
            ragMetricsRecorder.recordLatency("rag_compression_latency_ms", compressionLatencyMs);
            ragMetricsRecorder.recordGaugeValue("rag_context_document_count", compressionResult.getDocuments().size());
            ragMetricsRecorder.recordGaugeValue("rag_context_token_count", compressionResult.getTotalTokenCount());

            long answerStart = System.nanoTime();
            AnswerResult answerResult = answerApplicationService.answer(new AnswerCommand(
                command.getQueryId(),
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                command.getQuestion(),
                sessionContext.getRecentMessages(),
                sessionContext.getConversationSummary(),
                sessionContext.getLongTermPreferences(),
                compressionResult.getDocuments()
            ));
            long answerLatencyMs = elapsedMillis(answerStart);
            ragMetricsRecorder.recordLatency("rag_answer_latency_ms", answerLatencyMs);
            ragMetricsRecorder.recordLatency("rag_first_token_latency_ms", answerLatencyMs);

            long sessionWriteStart = System.nanoTime();
            SessionTurnResult sessionTurnResult = sessionContextApplicationService.recordTurn(new SessionTurnCommand(
                command.getQueryId(),
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                command.getQuestion(),
                answerResult.getAnswerText()
            ));
            long sessionWriteLatencyMs = elapsedMillis(sessionWriteStart);
            ragMetricsRecorder.recordLatency("rag_session_write_latency_ms", sessionWriteLatencyMs);

            long totalLatencyMs = elapsedMillis(totalStart);
            ragMetricsRecorder.recordLatency("rag_query_latency_ms", totalLatencyMs);
            ragMetricsRecorder.recordQuerySuccess();
            if (answerResult.isNoAnswer()) {
                ragMetricsRecorder.recordNoAnswer();
            }
            if (rewriteResult.isFallbackUsed() || rerankResult.isFallbackUsed()
                || compressionResult.isFallbackUsed() || answerResult.isFallbackUsed()
                || sessionTurnResult.isFallbackUsed()) {
                ragMetricsRecorder.recordFallback();
            }

            log.info("统一查询链路执行完成 traceId={} tenantId={} kbId={} sessionId={} queryId={} totalLatencyMs={} noAnswer={} fallbackUsed={} citationCount={}",
                traceId,
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                command.getQueryId(),
                totalLatencyMs,
                answerResult.isNoAnswer(),
                answerResult.isFallbackUsed(),
                answerResult.getCitations() == null ? 0 : answerResult.getCitations().size()
            );

            return new RagQueryResult(
                command.getQueryId(),
                traceId,
                sessionContext,
                rewriteResult,
                recallResult,
                rerankResult,
                compressionResult,
                answerResult,
                sessionTurnResult,
                sessionLatencyMs,
                rewriteLatencyMs,
                recallLatencyMs,
                rerankLatencyMs,
                compressionLatencyMs,
                answerLatencyMs,
                sessionWriteLatencyMs,
                totalLatencyMs
            );
        } catch (Exception exception) {
            ragMetricsRecorder.recordQueryFailed();
            long totalLatencyMs = elapsedMillis(totalStart);
            ragMetricsRecorder.recordLatency("rag_query_latency_ms", totalLatencyMs);
            log.error("统一查询链路执行失败 traceId={} tenantId={} kbId={} sessionId={} queryId={} totalLatencyMs={} reason={}",
                traceId,
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                command.getQueryId(),
                totalLatencyMs,
                exception.getMessage(),
                exception
            );
            throw exception;
        }
    }

    /**
     * 计算从起始时间到现在的毫秒耗时。
     *
     * @param startNano 纳秒起始时间
     * @return 毫秒耗时
     */
    private long elapsedMillis(long startNano) {
        return Math.max(0L, (System.nanoTime() - startNano) / 1_000_000L);
    }
}

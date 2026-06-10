package com.xm.rag.query.application;

import com.xm.rag.answer.application.AnswerResult;
import com.xm.rag.retrieval.application.CompressionResult;
import com.xm.rag.retrieval.application.QueryRewriteResult;
import com.xm.rag.retrieval.application.RecallResult;
import com.xm.rag.retrieval.application.RerankResult;
import com.xm.rag.session.application.SessionContextResult;
import com.xm.rag.session.application.SessionTurnResult;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * RAG 统一查询结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RagQueryResult {

    /**
     * 查询唯一标识。
     */
    private String queryId;

    /**
     * 当前请求链路追踪标识。
     */
    private String traceId;

    /**
     * 会话上下文结果。
     */
    private SessionContextResult sessionContext;

    /**
     * Query Rewrite 结果。
     */
    private QueryRewriteResult rewriteResult;

    /**
     * 混合召回结果。
     */
    private RecallResult recallResult;

    /**
     * rerank 结果。
     */
    private RerankResult rerankResult;

    /**
     * 上下文压缩结果。
     */
    private CompressionResult compressionResult;

    /**
     * 最终问答结果。
     */
    private AnswerResult answerResult;

    /**
     * 会话写回结果。
     */
    private SessionTurnResult sessionTurnResult;

    /**
     * 会话装载耗时，单位毫秒。
     */
    private long sessionLatencyMs;

    /**
     * Query Rewrite 耗时，单位毫秒。
     */
    private long rewriteLatencyMs;

    /**
     * 混合召回耗时，单位毫秒。
     */
    private long recallLatencyMs;

    /**
     * rerank 耗时，单位毫秒。
     */
    private long rerankLatencyMs;

    /**
     * 上下文压缩耗时，单位毫秒。
     */
    private long compressionLatencyMs;

    /**
     * 问答生成耗时，单位毫秒。
     */
    private long answerLatencyMs;

    /**
     * 会话写回耗时，单位毫秒。
     */
    private long sessionWriteLatencyMs;

    /**
     * 全链路总耗时，单位毫秒。
     */
    private long totalLatencyMs;
}

package com.xm.rag.query.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xm.rag.answer.application.AnswerApplicationService;
import com.xm.rag.answer.application.AnswerCitation;
import com.xm.rag.answer.application.AnswerCommand;
import com.xm.rag.answer.application.AnswerResult;
import com.xm.rag.retrieval.application.CompressedDocumentContext;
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
import com.xm.rag.retrieval.domain.RetrievalCandidate;
import com.xm.rag.retrieval.domain.RetrievalFilter;
import com.xm.rag.session.application.SessionContextApplicationService;
import com.xm.rag.session.application.SessionContextCommand;
import com.xm.rag.session.application.SessionContextResult;
import com.xm.rag.session.application.SessionTurnCommand;
import com.xm.rag.session.application.SessionTurnResult;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 统一查询编排服务测试。
 */
@ExtendWith(MockitoExtension.class)
class RagQueryApplicationServiceTest {

    /**
     * 会话上下文服务。
     */
    @Mock
    private SessionContextApplicationService sessionContextApplicationService;

    /**
     * Query Rewrite 服务。
     */
    @Mock
    private QueryRewriteApplicationService queryRewriteApplicationService;

    /**
     * 混合召回服务。
     */
    @Mock
    private RetrievalRecallApplicationService retrievalRecallApplicationService;

    /**
     * rerank 服务。
     */
    @Mock
    private RetrievalRerankApplicationService retrievalRerankApplicationService;

    /**
     * 上下文压缩服务。
     */
    @Mock
    private RetrievalCompressionApplicationService retrievalCompressionApplicationService;

    /**
     * 问答服务。
     */
    @Mock
    private AnswerApplicationService answerApplicationService;

    /**
     * 验证主链路会串起 session、rewrite、recall、rerank、compression、answer 和会话写回。
     */
    @Test
    void shouldExecuteWholeRagQueryPipeline() {
        RetrievalProperties retrievalProperties = new RetrievalProperties();
        retrievalProperties.setContextTokenBudget(2048);
        RagMetricsRecorder metricsRecorder = new RagMetricsRecorder(new SimpleMeterRegistry());
        RagQueryApplicationService service = new RagQueryApplicationService(
            sessionContextApplicationService,
            queryRewriteApplicationService,
            retrievalRecallApplicationService,
            retrievalRerankApplicationService,
            retrievalCompressionApplicationService,
            answerApplicationService,
            retrievalProperties,
            metricsRecorder
        );

        RetrievalFilter explicitFilter = new RetrievalFilter("tenant-a", "kb-a", List.of("doc-1"), List.of("制度A.pdf"), List.of("第一章"));
        RagQueryCommand command = new RagQueryCommand("query-1", "tenant-a", "kb-a", "session-1", "制度A的审批人是谁", explicitFilter);

        when(sessionContextApplicationService.loadContext(any(SessionContextCommand.class))).thenReturn(
            new SessionContextResult("agentscope-java", List.of("上一轮问题", "上一轮答案"), "这是会话摘要", List.of("偏好中文回答"), false)
        );
        when(queryRewriteApplicationService.rewrite(any(QueryRewriteCommand.class))).thenReturn(
            new QueryRewriteResult("制度A 审批人", explicitFilter, false, "rule-based")
        );
        when(retrievalRecallApplicationService.recall(any(RecallCommand.class))).thenReturn(
            new RecallResult(List.of(candidate("chunk-1", "doc-1")), true, true)
        );
        when(retrievalRerankApplicationService.rerank(any(RerankCommand.class))).thenReturn(
            new RerankResult(List.of(candidate("chunk-1", "doc-1")), false, "mock-rerank")
        );
        when(retrievalCompressionApplicationService.compress(any())).thenReturn(
            new CompressionResult(
                List.of(new CompressedDocumentContext(
                    "doc-1",
                    "tenant-a",
                    "kb-a",
                    List.of("chunk-1"),
                    List.of("第一章"),
                    "制度A.pdf",
                    List.of("lexical", "vector"),
                    "制度A由平台主管审批。",
                    128,
                    0.98D
                )),
                128,
                false
            )
        );
        when(answerApplicationService.answer(any(AnswerCommand.class))).thenReturn(
            new AnswerResult(
                "query-1",
                "tenant-a",
                "kb-a",
                "session-1",
                "制度A由平台主管审批。",
                false,
                false,
                "deepseek",
                "deepseek-chat",
                "answer-v1",
                "citation-v1",
                List.of(new AnswerCitation("doc-1", "制度A.pdf", List.of("chunk-1"), List.of("第一章"), "制度A由平台主管审批。"))
            )
        );
        when(sessionContextApplicationService.recordTurn(any(SessionTurnCommand.class))).thenReturn(
            new SessionTurnResult("agentscope-java", "更新后的摘要", List.of("制度A的审批人是谁", "制度A由平台主管审批。"), true, false)
        );

        RagQueryResult result = service.query(command, "trace-query-1");

        ArgumentCaptor<QueryRewriteCommand> rewriteCaptor = forClass(QueryRewriteCommand.class);
        verify(queryRewriteApplicationService).rewrite(rewriteCaptor.capture());
        assertThat(rewriteCaptor.getValue().getExplicitFilters()).isEqualTo(explicitFilter);
        assertThat(rewriteCaptor.getValue().getRecentMessages()).containsExactly("上一轮问题", "上一轮答案");

        ArgumentCaptor<AnswerCommand> answerCaptor = forClass(AnswerCommand.class);
        verify(answerApplicationService).answer(answerCaptor.capture());
        assertThat(answerCaptor.getValue().getCompressedContexts()).hasSize(1);
        assertThat(answerCaptor.getValue().getConversationSummary()).isEqualTo("这是会话摘要");

        ArgumentCaptor<SessionTurnCommand> turnCaptor = forClass(SessionTurnCommand.class);
        verify(sessionContextApplicationService).recordTurn(turnCaptor.capture());
        assertThat(turnCaptor.getValue().getAssistantAnswer()).isEqualTo("制度A由平台主管审批。");

        assertThat(result.getTraceId()).isEqualTo("trace-query-1");
        assertThat(result.getAnswerResult().getAnswerText()).isEqualTo("制度A由平台主管审批。");
        assertThat(result.getCompressionResult().getDocuments()).hasSize(1);
        assertThat(result.getTotalLatencyMs()).isGreaterThanOrEqualTo(0L);
    }

    /**
     * 验证回退和无答案结果会被正常返回。
     */
    @Test
    void shouldKeepFallbackAndNoAnswerState() {
        RetrievalProperties retrievalProperties = new RetrievalProperties();
        retrievalProperties.setContextTokenBudget(1024);
        RagMetricsRecorder metricsRecorder = new RagMetricsRecorder(new SimpleMeterRegistry());
        RagQueryApplicationService service = new RagQueryApplicationService(
            sessionContextApplicationService,
            queryRewriteApplicationService,
            retrievalRecallApplicationService,
            retrievalRerankApplicationService,
            retrievalCompressionApplicationService,
            answerApplicationService,
            retrievalProperties,
            metricsRecorder
        );

        RetrievalFilter explicitFilter = new RetrievalFilter("tenant-a", "kb-a", List.of(), List.of(), List.of());
        RagQueryCommand command = new RagQueryCommand("query-2", "tenant-a", "kb-a", "session-2", "没有答案的问题", explicitFilter);

        when(sessionContextApplicationService.loadContext(any(SessionContextCommand.class))).thenReturn(
            new SessionContextResult("agentscope-java", List.of(), "", List.of(), false)
        );
        when(queryRewriteApplicationService.rewrite(any(QueryRewriteCommand.class))).thenReturn(
            new QueryRewriteResult("没有答案的问题", explicitFilter, true, "fallback-rewrite")
        );
        when(retrievalRecallApplicationService.recall(any(RecallCommand.class))).thenReturn(
            new RecallResult(List.of(), false, false)
        );
        when(retrievalRerankApplicationService.rerank(any(RerankCommand.class))).thenReturn(
            new RerankResult(List.of(), true, "fallback-rerank")
        );
        when(retrievalCompressionApplicationService.compress(any())).thenReturn(
            new CompressionResult(List.of(), 0, true)
        );
        when(answerApplicationService.answer(any(AnswerCommand.class))).thenReturn(
            new AnswerResult(
                "query-2",
                "tenant-a",
                "kb-a",
                "session-2",
                "当前资料不足以回答该问题。",
                true,
                true,
                "deepseek",
                "deepseek-chat",
                "answer-v1",
                "citation-v1",
                List.of()
            )
        );
        when(sessionContextApplicationService.recordTurn(any(SessionTurnCommand.class))).thenReturn(
            new SessionTurnResult("agentscope-java", "", List.of(), false, true)
        );

        RagQueryResult result = service.query(command, "trace-query-2");

        assertThat(result.getAnswerResult().isNoAnswer()).isTrue();
        assertThat(result.getAnswerResult().isFallbackUsed()).isTrue();
        assertThat(result.getSessionTurnResult().isFallbackUsed()).isTrue();
    }

    /**
     * 构造检索候选结果。
     *
     * @param chunkId 切块标识
     * @param documentId 文档标识
     * @return 检索候选对象
     */
    private RetrievalCandidate candidate(String chunkId, String documentId) {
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
            "制度A.pdf",
            "制度A由平台主管审批。",
            32,
            16,
            List.of("lexical", "vector"),
            0.95D,
            0.92D,
            0.97D,
            0.98D,
            "chunk-v1",
            "embedding-v1",
            "index-v1"
        );
    }
}

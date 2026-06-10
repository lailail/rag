package com.xm.rag.query.api;

import com.xm.rag.observability.TraceIdHolder;
import com.xm.rag.query.application.RagQueryApplicationService;
import com.xm.rag.query.application.RagQueryCommand;
import com.xm.rag.query.application.RagQueryResult;
import com.xm.rag.retrieval.domain.RetrievalFilter;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 统一问答接口。
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/query")
@ConditionalOnProperty(prefix = "rag.query", name = "enabled", havingValue = "true", matchIfMissing = true)
public class QueryController {

    /**
     * 查询编排服务。
     */
    private final RagQueryApplicationService ragQueryApplicationService;

    /**
     * 构造统一问答控制器。
     *
     * @param ragQueryApplicationService 查询编排服务
     */
    public QueryController(RagQueryApplicationService ragQueryApplicationService) {
        this.ragQueryApplicationService = ragQueryApplicationService;
    }

    /**
     * 执行统一问答查询。
     *
     * @param request 接口请求体
     * @return 接口响应体
     */
    @PostMapping("/answer")
    public ResponseEntity<AnswerQueryResponse> answer(@Valid @RequestBody AnswerQueryRequest request) {
        String traceId = TraceIdHolder.getOrCreateTraceId();
        log.info("收到统一问答请求 traceId={} tenantId={} kbId={} sessionId={} queryId={}",
            traceId,
            request.getTenantId(),
            request.getKbId(),
            request.getSessionId(),
            request.getQueryId()
        );

        RagQueryResult result = ragQueryApplicationService.query(new RagQueryCommand(
            request.getQueryId(),
            request.getTenantId(),
            request.getKbId(),
            request.getSessionId(),
            request.getQuestion(),
            new RetrievalFilter(
                request.getTenantId(),
                request.getKbId(),
                request.getDocumentIds(),
                request.getFileNames(),
                request.getSectionPaths()
            )
        ), traceId);

        log.info("统一问答请求处理完成 traceId={} tenantId={} kbId={} sessionId={} queryId={} totalLatencyMs={} noAnswer={} fallbackUsed={}",
            result.getTraceId(),
            request.getTenantId(),
            request.getKbId(),
            request.getSessionId(),
            request.getQueryId(),
            result.getTotalLatencyMs(),
            result.getAnswerResult().isNoAnswer(),
            result.getAnswerResult().isFallbackUsed()
        );

        return ResponseEntity.ok(new AnswerQueryResponse(
            result.getQueryId(),
            result.getTraceId(),
            result.getAnswerResult().getAnswerText(),
            result.getAnswerResult().isNoAnswer(),
            result.getAnswerResult().isFallbackUsed(),
            result.getAnswerResult().getCitations(),
            result.getTotalLatencyMs()
        ));
    }
}

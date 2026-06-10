package com.xm.rag.query.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xm.rag.answer.application.AnswerCitation;
import com.xm.rag.answer.application.AnswerResult;
import com.xm.rag.observability.TraceIdFilter;
import com.xm.rag.query.application.RagQueryApplicationService;
import com.xm.rag.query.application.RagQueryResult;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 统一问答控制器测试。
 */
@WebMvcTest(QueryController.class)
@TestPropertySource(properties = "rag.query.enabled=true")
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class QueryControllerTest {

    /**
     * MockMvc 客户端。
     */
    private final MockMvc mockMvc;

    /**
     * JSON 工具。
     */
    private final ObjectMapper objectMapper;

    /**
     * 查询编排服务。
     */
    @MockBean
    private RagQueryApplicationService ragQueryApplicationService;

    /**
     * 构造测试类。
     *
     * @param mockMvc MockMvc 客户端
     * @param objectMapper JSON 工具
     */
    QueryControllerTest(MockMvc mockMvc, ObjectMapper objectMapper) {
        this.mockMvc = mockMvc;
        this.objectMapper = objectMapper;
    }

    /**
     * 验证统一问答接口会返回答案和 traceId。
     *
     * @throws Exception 测试异常
     */
    @Test
    void shouldAnswerQueryAndReturnTraceHeader() throws Exception {
        when(ragQueryApplicationService.query(any(), any())).thenReturn(
            new RagQueryResult(
                "query-1",
                "trace-web-1",
                null,
                null,
                null,
                null,
                null,
                new AnswerResult(
                    "query-1",
                    "tenant-a",
                    "kb-a",
                    "session-a",
                    "制度A由平台主管审批。",
                    false,
                    false,
                    "deepseek",
                    "deepseek-chat",
                    "answer-v1",
                    "citation-v1",
                    List.of(new AnswerCitation("doc-1", "制度A.pdf", List.of("chunk-1"), List.of("第一章"), "制度A由平台主管审批。"))
                ),
                null,
                0L,
                0L,
                0L,
                0L,
                0L,
                0L,
                0L,
                88L
            )
        );

        AnswerQueryRequest request = new AnswerQueryRequest();
        request.setQueryId("query-1");
        request.setTenantId("tenant-a");
        request.setKbId("kb-a");
        request.setSessionId("session-a");
        request.setQuestion("制度A的审批人是谁");
        request.setDocumentIds(List.of("doc-1"));
        request.setFileNames(List.of("制度A.pdf"));
        request.setSectionPaths(List.of("第一章"));

        mockMvc.perform(post("/api/v1/query/answer")
                .contentType(MediaType.APPLICATION_JSON)
                .header(TraceIdFilter.TRACE_ID_HEADER, "trace-web-1")
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(header().string(TraceIdFilter.TRACE_ID_HEADER, "trace-web-1"))
            .andExpect(jsonPath("$.queryId").value("query-1"))
            .andExpect(jsonPath("$.traceId").value("trace-web-1"))
            .andExpect(jsonPath("$.answerText").value("制度A由平台主管审批。"))
            .andExpect(jsonPath("$.citations[0].documentId").value("doc-1"));
    }

    /**
     * 注入 TraceId 过滤器，确保控制器测试覆盖链路透传。
     */
    @TestConfiguration
    static class QueryControllerTestConfiguration {

        /**
         * 提供 TraceId 过滤器。
         *
         * @return TraceId 过滤器
         */
        @Bean
        TraceIdFilter traceIdFilter() {
            return new TraceIdFilter();
        }
    }
}

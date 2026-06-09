package com.xm.rag.index.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xm.rag.index.application.ReindexApplicationService;
import com.xm.rag.index.application.ReindexResult;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 单文档重建控制器测试。
 */
@WebMvcTest(ReindexController.class)
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class ReindexControllerTest {

    /**
     * MockMvc 客户端。
     */
    private final MockMvc mockMvc;

    /**
     * JSON 序列化工具。
     */
    private final ObjectMapper objectMapper;

    /**
     * 单文档重建应用服务。
     */
    @MockBean
    private ReindexApplicationService reindexApplicationService;

    /**
     * 构造测试类。
     *
     * @param mockMvc MockMvc
     * @param objectMapper ObjectMapper
     */
    ReindexControllerTest(MockMvc mockMvc, ObjectMapper objectMapper) {
        this.mockMvc = mockMvc;
        this.objectMapper = objectMapper;
    }

    /**
     * 验证单文档重建接口。
     */
    @Test
    void shouldRebuildDocument() throws Exception {
        when(reindexApplicationService.reindexDocument(any())).thenReturn(new ReindexResult("doc-1", "chunk-task-1", true));

        ReindexDocumentRequest request = new ReindexDocumentRequest();
        request.setTenantId("tenant-a");
        request.setKbId("kb-a");
        request.setDocumentId("doc-1");
        request.setTargetChunkStrategyVersion("chunk-v1");
        request.setTargetEmbeddingVersion("embedding-v1");
        request.setTargetIndexVersion("index-v1");
        request.setForce(true);
        request.setReason("手动重建");

        mockMvc.perform(post("/api/v1/index/rebuild")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.documentId").value("doc-1"))
            .andExpect(jsonPath("$.chunkTaskId").value("chunk-task-1"))
            .andExpect(jsonPath("$.force").value(true));
    }
}

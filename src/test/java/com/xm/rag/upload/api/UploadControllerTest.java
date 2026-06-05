package com.xm.rag.upload.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xm.rag.upload.application.CompleteUploadCommand;
import com.xm.rag.upload.application.CompleteUploadResult;
import com.xm.rag.upload.application.InitUploadSessionResult;
import com.xm.rag.upload.application.MarkUploadPartCompletedCommand;
import com.xm.rag.upload.application.MarkUploadPartCompletedResult;
import com.xm.rag.upload.application.UploadSessionApplicationService;
import com.xm.rag.upload.domain.PartUploadDescriptor;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.web.servlet.MockMvc;

/**
 * 上传控制器测试。
 */
@WebMvcTest(UploadController.class)
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class UploadControllerTest {

    /**
     * MockMvc 客户端。
     */
    private final MockMvc mockMvc;

    /**
     * JSON 序列化工具。
     */
    private final ObjectMapper objectMapper;

    /**
     * 上传应用服务。
     */
    @MockBean
    private UploadSessionApplicationService uploadSessionApplicationService;

    /**
     * 构造测试类。
     *
     * @param mockMvc MockMvc
     * @param objectMapper ObjectMapper
     */
    UploadControllerTest(MockMvc mockMvc, ObjectMapper objectMapper) {
        this.mockMvc = mockMvc;
        this.objectMapper = objectMapper;
    }

    /**
     * 验证初始化上传接口。
     */
    @Test
    void shouldInitializeUploadSession() throws Exception {
        when(uploadSessionApplicationService.initUploadSession(any())).thenReturn(
            new InitUploadSessionResult(
                "session-1",
                "rag-docs",
                "uploads/tenant-a/final/example.pdf",
                5L * 1024 * 1024,
                3,
                Instant.parse("2026-06-05T14:00:00Z"),
                List.of(new PartUploadDescriptor(1, "uploads/tenant-a/parts/1", "https://minio.local/upload"))
            )
        );

        InitUploadSessionRequest request = new InitUploadSessionRequest(
            "tenant-a",
            "kb-a",
            "example.pdf",
            "application/pdf",
            11L * 1024 * 1024,
            null
        );

        mockMvc.perform(post("/api/v1/uploads/init")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.uploadSessionId").value("session-1"))
            .andExpect(jsonPath("$.partCount").value(3))
            .andExpect(jsonPath("$.parts[0].partNumber").value(1));
    }

    /**
     * 验证标记分片完成接口。
     */
    @Test
    void shouldMarkUploadPartCompleted() throws Exception {
        when(uploadSessionApplicationService.markPartCompleted(any(MarkUploadPartCompletedCommand.class))).thenReturn(
            new MarkUploadPartCompletedResult("session-1", 1, 3, false)
        );

        MarkUploadPartCompletedRequest request = new MarkUploadPartCompletedRequest("etag-1");

        mockMvc.perform(post("/api/v1/uploads/session-1/parts/1/complete")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.uploadedPartCount").value(1));
    }

    /**
     * 验证完成上传接口。
     */
    @Test
    void shouldCompleteUploadSession() throws Exception {
        when(uploadSessionApplicationService.completeUploadSession(any(CompleteUploadCommand.class))).thenReturn(
            new CompleteUploadResult("session-1", "doc-1", "task-1", "uploads/final/example.pdf")
        );

        mockMvc.perform(post("/api/v1/uploads/session-1/complete"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.documentId").value("doc-1"))
            .andExpect(jsonPath("$.indexTaskId").value("task-1"));
    }
}

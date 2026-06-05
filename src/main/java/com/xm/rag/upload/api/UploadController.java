package com.xm.rag.upload.api;

import com.xm.rag.upload.application.CompleteUploadCommand;
import com.xm.rag.upload.application.CompleteUploadResult;
import com.xm.rag.upload.application.InitUploadSessionCommand;
import com.xm.rag.upload.application.InitUploadSessionResult;
import com.xm.rag.upload.application.MarkUploadPartCompletedCommand;
import com.xm.rag.upload.application.MarkUploadPartCompletedResult;
import com.xm.rag.upload.application.UploadSessionApplicationService;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 上传接口控制器。
 */
@RestController
@RequestMapping("/api/v1/uploads")
@ConditionalOnProperty(prefix = "rag.upload", name = "enabled", havingValue = "true", matchIfMissing = true)
public class UploadController {

    private final UploadSessionApplicationService uploadSessionApplicationService;

    /**
     * 构造控制器。
     *
     * @param uploadSessionApplicationService 上传服务
     */
    public UploadController(UploadSessionApplicationService uploadSessionApplicationService) {
        this.uploadSessionApplicationService = uploadSessionApplicationService;
    }

    /**
     * 初始化上传会话。
     *
     * @param request 请求体
     * @return 初始化结果
     */
    @PostMapping("/init")
    public InitUploadSessionResult initUploadSession(@Valid @RequestBody InitUploadSessionRequest request) {
        return uploadSessionApplicationService.initUploadSession(new InitUploadSessionCommand(
            request.tenantId(),
            request.kbId(),
            request.fileName(),
            request.contentType(),
            request.fileSize(),
            request.requestedPartSize()
        ));
    }

    /**
     * 标记指定分片已完成上传。
     *
     * @param uploadSessionId 上传会话 ID
     * @param partNumber 分片号
     * @param request 请求体
     * @return 标记结果
     */
    @PostMapping("/{uploadSessionId}/parts/{partNumber}/complete")
    public MarkUploadPartCompletedResult markPartCompleted(@PathVariable String uploadSessionId,
                                                           @PathVariable int partNumber,
                                                           @Valid @RequestBody MarkUploadPartCompletedRequest request) {
        return uploadSessionApplicationService.markPartCompleted(
            new MarkUploadPartCompletedCommand(uploadSessionId, partNumber, request.etag())
        );
    }

    /**
     * 完成上传会话。
     *
     * @param uploadSessionId 上传会话 ID
     * @return 完成结果
     */
    @PostMapping("/{uploadSessionId}/complete")
    public CompleteUploadResult completeUpload(@PathVariable String uploadSessionId) {
        return uploadSessionApplicationService.completeUploadSession(new CompleteUploadCommand(uploadSessionId));
    }
}

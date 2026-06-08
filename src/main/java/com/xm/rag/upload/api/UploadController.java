package com.xm.rag.upload.api;

import com.xm.rag.upload.application.CompleteUploadCommand;
import com.xm.rag.upload.application.CompleteUploadResult;
import com.xm.rag.upload.application.InitUploadSessionCommand;
import com.xm.rag.upload.application.InitUploadSessionResult;
import com.xm.rag.upload.application.MarkUploadPartCompletedCommand;
import com.xm.rag.upload.application.MarkUploadPartCompletedResult;
import com.xm.rag.upload.application.UploadSessionApplicationService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 上传接口控制器。
 */
@Slf4j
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
        log.info(
            "收到初始化上传请求 tenantId={} kbId={} fileName={} fileSize={}",
            request.getTenantId(),
            request.getKbId(),
            request.getFileName(),
            request.getFileSize()
        );
        return uploadSessionApplicationService.initUploadSession(new InitUploadSessionCommand(
            request.getTenantId(),
            request.getKbId(),
            request.getFileName(),
            request.getContentType(),
            request.getFileSize(),
            request.getRequestedPartSize()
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
        log.info(
            "收到分片完成请求 sessionId={} partNumber={} etag={}",
            uploadSessionId,
            partNumber,
            request.getEtag()
        );
        return uploadSessionApplicationService.markPartCompleted(
            new MarkUploadPartCompletedCommand(uploadSessionId, partNumber, request.getEtag())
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
        log.info("收到完成上传请求 sessionId={}", uploadSessionId);
        return uploadSessionApplicationService.completeUploadSession(new CompleteUploadCommand(uploadSessionId));
    }
}

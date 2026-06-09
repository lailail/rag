package com.xm.rag.index.api;

import com.xm.rag.index.application.ReindexApplicationService;
import com.xm.rag.index.application.ReindexCommand;
import com.xm.rag.index.application.ReindexResult;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 单文档重建控制器。
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/index")
@ConditionalOnProperty(prefix = "rag.index", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ReindexController {

    private final ReindexApplicationService reindexApplicationService;

    /**
     * 构造控制器。
     *
     * @param reindexApplicationService 单文档重建应用服务
     */
    public ReindexController(ReindexApplicationService reindexApplicationService) {
        this.reindexApplicationService = reindexApplicationService;
    }

    /**
     * 发起单文档重建。
     *
     * @param request 单文档重建请求
     * @return 重建结果
     */
    @PostMapping("/rebuild")
    public ReindexResult rebuildDocument(@Valid @RequestBody ReindexDocumentRequest request) {
        log.warn("收到单文档重建请求 tenantId={} kbId={} documentId={} force={} reason={}",
            request.getTenantId(),
            request.getKbId(),
            request.getDocumentId(),
            request.isForce(),
            request.getReason()
        );
        return reindexApplicationService.reindexDocument(new ReindexCommand(
            request.getTenantId(),
            request.getKbId(),
            request.getDocumentId(),
            request.getTargetChunkStrategyVersion(),
            request.getTargetEmbeddingVersion(),
            request.getTargetIndexVersion(),
            request.isForce(),
            request.getReason()
        ));
    }
}

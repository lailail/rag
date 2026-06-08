package com.xm.rag.chunk.application;

import com.xm.rag.chunk.domain.DocumentParsedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 切块应用服务骨架。
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "rag.chunk", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DocumentChunkApplicationService {

    /**
     * 处理文档解析完成事件。
     *
     * @param event 解析完成事件
     */
    public void processDocumentParsedEvent(DocumentParsedEvent event) {
        // Phase 2 先把切块任务和事件骨架接上，真正的切块逻辑在 Phase 3 落地。
        log.info(
            "收到切块任务骨架事件 tenantId={} kbId={} documentId={} chunkTaskId={}",
            event.getTenantId(),
            event.getKbId(),
            event.getDocumentId(),
            event.getChunkTaskId()
        );
    }
}

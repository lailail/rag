package com.xm.rag.chunk.port;

import com.xm.rag.chunk.domain.ChunkedDocumentEvent;

/**
 * 切块完成事件发布端口。
 */
public interface ChunkedDocumentEventPublisher {

    /**
     * 发布切块完成事件。
     *
     * @param event 切块完成事件
     */
    void publish(ChunkedDocumentEvent event);
}

package com.xm.rag.chunk.port;

import com.xm.rag.chunk.domain.DocumentParsedEvent;

/**
 * 文档解析完成事件发布端口。
 */
public interface DocumentParsedEventPublisher {

    /**
     * 发布文档解析完成事件。
     *
     * @param event 解析完成事件
     */
    void publish(DocumentParsedEvent event);
}

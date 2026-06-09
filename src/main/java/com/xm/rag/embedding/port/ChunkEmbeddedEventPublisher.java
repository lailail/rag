package com.xm.rag.embedding.port;

import com.xm.rag.embedding.domain.ChunkEmbeddedEvent;

/**
 * 向量化完成事件发布端口。
 */
public interface ChunkEmbeddedEventPublisher {

    /**
     * 发布向量化完成事件。
     *
     * @param event 向量化完成事件
     */
    void publish(ChunkEmbeddedEvent event);
}

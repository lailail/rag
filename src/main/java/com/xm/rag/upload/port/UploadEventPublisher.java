package com.xm.rag.upload.port;

import com.xm.rag.upload.domain.UploadCompletedEvent;

/**
 * 上传事件发布端口。
 */
public interface UploadEventPublisher {

    /**
     * 发布上传完成事件。
     *
     * @param event 上传完成事件
     */
    void publish(UploadCompletedEvent event);
}

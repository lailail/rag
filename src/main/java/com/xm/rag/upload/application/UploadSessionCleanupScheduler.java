package com.xm.rag.upload.application;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 上传会话清理调度器。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "rag.upload", name = "enabled", havingValue = "true", matchIfMissing = true)
public class UploadSessionCleanupScheduler {

    private final UploadSessionCleanupApplicationService applicationService;
    private final UploadProperties properties;

    /**
     * 构造调度器。
     *
     * @param applicationService 清理应用服务
     * @param properties 上传配置
     */
    public UploadSessionCleanupScheduler(UploadSessionCleanupApplicationService applicationService,
                                         UploadProperties properties) {
        this.applicationService = applicationService;
        this.properties = properties;
    }

    /**
     * 定时清理已经过期的上传会话。
     */
    @Scheduled(fixedDelayString = "${rag.upload.cleanup-fixed-delay-seconds:300}000")
    public void cleanupExpiredSessions() {
        if (!properties.isCleanupEnabled()) {
            return;
        }
        log.info("开始执行过期上传会话清理任务");
        applicationService.cleanupExpiredUploadSessions();
    }
}

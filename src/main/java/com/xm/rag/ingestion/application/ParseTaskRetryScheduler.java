package com.xm.rag.ingestion.application;

import com.xm.rag.ingestion.port.DocumentParsingRepository;
import com.xm.rag.upload.domain.UploadCompletedEvent;
import java.time.Clock;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 解析失败任务重试调度器。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "rag.parse", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ParseTaskRetryScheduler {

    private final DocumentParsingRepository repository;
    private final DocumentParseApplicationService applicationService;
    private final Clock clock;
    private final DocumentParseProperties properties;

    /**
     * 构造调度器。
     *
     * @param repository 解析仓储
     * @param applicationService 解析应用服务
     * @param clock 系统时钟
     * @param properties 解析配置
     */
    public ParseTaskRetryScheduler(DocumentParsingRepository repository,
                                   DocumentParseApplicationService applicationService,
                                   Clock clock,
                                   DocumentParseProperties properties) {
        this.repository = repository;
        this.applicationService = applicationService;
        this.clock = clock;
        this.properties = properties;
    }

    /**
     * 扫描到期的解析重试任务并重新进入解析链路。
     */
    @Scheduled(fixedDelayString = "${rag.parse.retry-scheduler-fixed-delay-seconds:60}000")
    public void retryDueTasks() {
        if (!properties.isRetrySchedulerEnabled()) {
            return;
        }
        List<UploadCompletedEvent> events = repository.findRetryableParseEvents(
            clock.instant(),
            properties.getRetryBatchSize()
        );
        if (events.isEmpty()) {
            return;
        }
        log.info("扫描到待重试解析任务 count={}", events.size());
        for (UploadCompletedEvent event : events) {
            log.info(
                "准备重试解析任务 tenantId={} kbId={} sessionId={} documentId={} indexTaskId={}",
                event.getTenantId(),
                event.getKbId(),
                event.getUploadSessionId(),
                event.getDocumentId(),
                event.getIndexTaskId()
            );
            applicationService.processUploadCompletedEvent(event);
        }
    }
}

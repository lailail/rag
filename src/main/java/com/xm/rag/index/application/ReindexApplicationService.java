package com.xm.rag.index.application;

import com.xm.rag.chunk.application.ChunkProperties;
import com.xm.rag.chunk.domain.DocumentParsedEvent;
import com.xm.rag.chunk.port.DocumentParsedEventPublisher;
import com.xm.rag.embedding.application.EmbeddingProperties;
import com.xm.rag.index.domain.ReindexDocumentState;
import com.xm.rag.index.port.ChunkIndexCleaner;
import com.xm.rag.index.port.DocumentReindexRepository;
import java.time.Clock;
import java.time.Instant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 单文档重建应用服务。
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "rag.index", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ReindexApplicationService {

    private final DocumentReindexRepository repository;
    private final ChunkIndexCleaner chunkIndexCleaner;
    private final DocumentParsedEventPublisher eventPublisher;
    private final ChunkProperties chunkProperties;
    private final EmbeddingProperties embeddingProperties;
    private final IndexProperties indexProperties;
    private final Clock clock;

    /**
     * 构造单文档重建应用服务。
     *
     * @param repository 重建持久化端口
     * @param chunkIndexCleaner 历史索引清理端口
     * @param eventPublisher 文档解析完成事件发布端口
     * @param chunkProperties 切块配置
     * @param embeddingProperties 向量化配置
     * @param indexProperties 索引配置
     * @param clock 系统时钟
     */
    public ReindexApplicationService(DocumentReindexRepository repository,
                                     ChunkIndexCleaner chunkIndexCleaner,
                                     DocumentParsedEventPublisher eventPublisher,
                                     ChunkProperties chunkProperties,
                                     EmbeddingProperties embeddingProperties,
                                     IndexProperties indexProperties,
                                     Clock clock) {
        this.repository = repository;
        this.chunkIndexCleaner = chunkIndexCleaner;
        this.eventPublisher = eventPublisher;
        this.chunkProperties = chunkProperties;
        this.embeddingProperties = embeddingProperties;
        this.indexProperties = indexProperties;
        this.clock = clock;
    }

    /**
     * 发起单文档重建。
     *
     * @param command 重建命令
     * @return 重建结果
     */
    public ReindexResult reindexDocument(ReindexCommand command) {
        validateRequestedVersions(command);

        ReindexDocumentState state = repository.findDocumentState(command.getDocumentId())
            .orElseThrow(() -> new IllegalArgumentException("未找到可重建文档: " + command.getDocumentId()));
        validateDocumentOwnership(command, state);
        validateParsedState(state);
        validateReindexTrigger(command, state);

        Instant now = clock.instant();
        log.warn("开始发起单文档重建 tenantId={} kbId={} documentId={} force={} reason={} currentChunkVersion={} currentEmbeddingVersion={} currentIndexVersion={} targetChunkVersion={} targetEmbeddingVersion={} targetIndexVersion={}",
            command.getTenantId(),
            command.getKbId(),
            command.getDocumentId(),
            command.isForce(),
            command.getReason(),
            state.getCurrentChunkStrategyVersion(),
            state.getCurrentEmbeddingVersion(),
            state.getCurrentIndexVersion(),
            command.getTargetChunkStrategyVersion(),
            command.getTargetEmbeddingVersion(),
            command.getTargetIndexVersion()
        );

        // 先清理旧索引文档和旧元数据，避免重建后出现重复召回和脏数据残留。
        chunkIndexCleaner.deleteDocumentIndex(command.getTenantId(), command.getKbId(), command.getDocumentId());
        repository.deleteExistingMetadata(command.getTenantId(), command.getKbId(), command.getDocumentId());

        String chunkTaskId = repository.createChunkTaskForReindex(command, now);
        eventPublisher.publish(new DocumentParsedEvent(
            command.getTenantId(),
            command.getKbId(),
            command.getDocumentId(),
            chunkTaskId
        ));

        log.warn("单文档重建任务已创建 tenantId={} kbId={} documentId={} chunkTaskId={} force={}",
            command.getTenantId(),
            command.getKbId(),
            command.getDocumentId(),
            chunkTaskId,
            command.isForce()
        );
        return new ReindexResult(command.getDocumentId(), chunkTaskId, command.isForce());
    }

    /**
     * 校验请求版本必须与当前运行配置一致，避免请求版本与实际执行版本不一致。
     *
     * @param command 重建命令
     */
    private void validateRequestedVersions(ReindexCommand command) {
        if (!chunkProperties.getStrategyVersion().equals(command.getTargetChunkStrategyVersion())) {
            throw new IllegalArgumentException("目标切块版本必须与当前运行配置一致");
        }
        if (!embeddingProperties.getEmbeddingVersion().equals(command.getTargetEmbeddingVersion())) {
            throw new IllegalArgumentException("目标向量版本必须与当前运行配置一致");
        }
        if (!indexProperties.getIndexVersion().equals(command.getTargetIndexVersion())) {
            throw new IllegalArgumentException("目标索引版本必须与当前运行配置一致");
        }
    }

    /**
     * 校验文档归属信息。
     *
     * @param command 重建命令
     * @param state 文档状态
     */
    private void validateDocumentOwnership(ReindexCommand command, ReindexDocumentState state) {
        if (!command.getTenantId().equals(state.getTenantId()) || !command.getKbId().equals(state.getKbId())) {
            throw new IllegalArgumentException("重建请求中的 tenantId 或 kbId 与文档归属不一致");
        }
    }

    /**
     * 校验文档必须已经完成成功解析。
     *
     * @param state 文档状态
     */
    private void validateParsedState(ReindexDocumentState state) {
        if (!state.isParsed()) {
            throw new IllegalStateException("文档尚未成功解析，不能发起重建");
        }
    }

    /**
     * 校验重建触发条件。
     *
     * @param command 重建命令
     * @param state 文档状态
     */
    private void validateReindexTrigger(ReindexCommand command, ReindexDocumentState state) {
        boolean chunkChanged = !command.getTargetChunkStrategyVersion().equals(state.getCurrentChunkStrategyVersion());
        boolean embeddingChanged = !command.getTargetEmbeddingVersion().equals(state.getCurrentEmbeddingVersion());
        boolean indexChanged = !command.getTargetIndexVersion().equals(state.getCurrentIndexVersion());
        if (!command.isForce() && !chunkChanged && !embeddingChanged && !indexChanged) {
            throw new IllegalArgumentException("版本未变化时，必须显式使用 force=true 才允许重建");
        }
    }
}

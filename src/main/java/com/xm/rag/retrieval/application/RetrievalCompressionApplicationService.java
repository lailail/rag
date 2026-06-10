package com.xm.rag.retrieval.application;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 上下文压缩应用服务。
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "rag.retrieval", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RetrievalCompressionApplicationService {

    private final ContextCompressionService contextCompressionService;
    private final RetrievalProperties retrievalProperties;

    /**
     * 构造上下文压缩应用服务。
     *
     * @param contextCompressionService 压缩服务
     * @param retrievalProperties 检索配置
     */
    public RetrievalCompressionApplicationService(ContextCompressionService contextCompressionService,
                                                  RetrievalProperties retrievalProperties) {
        this.contextCompressionService = contextCompressionService;
        this.retrievalProperties = retrievalProperties;
    }

    /**
     * 执行上下文压缩。
     *
     * @param command 压缩命令
     * @return 压缩结果
     */
    public CompressionResult compress(CompressionCommand command) {
        log.info("开始执行上下文压缩 tenantId={} kbId={} sessionId={} queryId={} candidateCount={} compressionEnabled={} documentLimit={} tokenBudget={}",
            command.getTenantId(),
            command.getKbId(),
            command.getSessionId(),
            command.getQueryId(),
            command.getCandidates() == null ? 0 : command.getCandidates().size(),
            retrievalProperties.isCompressionEnabled(),
            retrievalProperties.getCompressedDocumentLimit(),
            command.getContextTokenBudget()
        );

        if (!retrievalProperties.isCompressionEnabled()) {
            CompressionResult fallbackResult = contextCompressionService.compress(
                command.getCandidates(),
                retrievalProperties.getCompressedDocumentLimit(),
                command.getContextTokenBudget(),
                retrievalProperties.getAdjacentChunkWindow()
            );
            fallbackResult.setFallbackUsed(true);
            log.info("上下文压缩已关闭，直接返回基础聚合结果 tenantId={} kbId={} sessionId={} queryId={} documentCount={} totalTokens={}",
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                command.getQueryId(),
                fallbackResult.getDocuments().size(),
                fallbackResult.getTotalTokenCount()
            );
            return fallbackResult;
        }

        try {
            CompressionResult result = contextCompressionService.compress(
                command.getCandidates(),
                retrievalProperties.getCompressedDocumentLimit(),
                command.getContextTokenBudget(),
                retrievalProperties.getAdjacentChunkWindow()
            );
            log.info("上下文压缩执行完成 tenantId={} kbId={} sessionId={} queryId={} documentCount={} totalTokens={}",
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                command.getQueryId(),
                result.getDocuments().size(),
                result.getTotalTokenCount()
            );
            return result;
        } catch (Exception exception) {
            CompressionResult fallbackResult = contextCompressionService.compress(
                command.getCandidates(),
                retrievalProperties.getCompressedDocumentLimit(),
                command.getContextTokenBudget(),
                0
            );
            fallbackResult.setFallbackUsed(true);
            log.warn("上下文压缩执行失败，回退到基础文档聚合 tenantId={} kbId={} sessionId={} queryId={} documentCount={} totalTokens={} reason={}",
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                command.getQueryId(),
                fallbackResult.getDocuments().size(),
                fallbackResult.getTotalTokenCount(),
                exception.getMessage(),
                exception
            );
            return fallbackResult;
        }
    }
}

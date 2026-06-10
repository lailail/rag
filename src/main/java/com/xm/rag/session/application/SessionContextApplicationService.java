package com.xm.rag.session.application;

import com.xm.rag.session.domain.SessionMessage;
import com.xm.rag.session.domain.SessionMessageRole;
import com.xm.rag.session.domain.SessionSnapshot;
import com.xm.rag.session.port.SessionMemoryProvider;
import com.xm.rag.session.port.SessionSummaryProvider;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 会话上下文应用服务。
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "rag.session", name = "enabled", havingValue = "true", matchIfMissing = true)
public class SessionContextApplicationService {

    private final SessionMemoryProvider memoryProvider;
    private final SessionSummaryProvider summaryProvider;
    private final SessionMemoryProperties properties;

    /**
     * 构造会话上下文应用服务。
     *
     * @param memoryProvider 会话记忆提供方
     * @param summaryProvider 会话摘要提供方
     * @param properties 会话配置
     */
    public SessionContextApplicationService(SessionMemoryProvider memoryProvider,
                                            SessionSummaryProvider summaryProvider,
                                            SessionMemoryProperties properties) {
        this.memoryProvider = memoryProvider;
        this.summaryProvider = summaryProvider;
        this.properties = properties;
    }

    /**
     * 装载当前问题所需的会话上下文。
     *
     * @param command 上下文装载命令
     * @return 会话上下文结果
     */
    public SessionContextResult loadContext(SessionContextCommand command) {
        log.info("开始装载会话上下文 tenantId={} kbId={} sessionId={} queryId={} provider={}",
            command.getTenantId(),
            command.getKbId(),
            command.getSessionId(),
            command.getQueryId(),
            memoryProvider.providerName()
        );

        SessionSnapshot snapshot = memoryProvider.loadOrCreateSession(
            command.getTenantId(),
            command.getKbId(),
            command.getSessionId()
        );

        SessionContextResult result = new SessionContextResult(
            memoryProvider.providerName(),
            extractMessageTexts(snapshot.getRecentMessages()),
            sanitizeText(snapshot.getConversationSummary()),
            sanitizeList(snapshot.getLongTermPreferences()),
            false
        );

        log.info("会话上下文装载完成 tenantId={} kbId={} sessionId={} queryId={} recentMessageCount={} preferenceCount={} totalMessageCount={}",
            command.getTenantId(),
            command.getKbId(),
            command.getSessionId(),
            command.getQueryId(),
            result.getRecentMessages().size(),
            result.getLongTermPreferences().size(),
            snapshot.getTotalMessageCount()
        );
        return result;
    }

    /**
     * 记录一轮问答并按阈值刷新摘要。
     *
     * @param command 会话轮次写入命令
     * @return 写入结果
     */
    public SessionTurnResult recordTurn(SessionTurnCommand command) {
        log.info("开始写入会话轮次 tenantId={} kbId={} sessionId={} queryId={} provider={} summaryProvider={}",
            command.getTenantId(),
            command.getKbId(),
            command.getSessionId(),
            command.getQueryId(),
            memoryProvider.providerName(),
            summaryProvider.providerName()
        );

        SessionSnapshot snapshot = memoryProvider.loadOrCreateSession(
            command.getTenantId(),
            command.getKbId(),
            command.getSessionId()
        );

        List<SessionMessage> updatedMessages = new ArrayList<>(defaultMessages(snapshot.getRecentMessages()));
        // 每轮固定追加一条用户消息和一条助手消息，确保后续 Query Rewrite 与问答阶段能读取完整近因上下文。
        updatedMessages.add(new SessionMessage(SessionMessageRole.USER, sanitizeText(command.getUserQuestion()), Instant.now()));
        updatedMessages.add(new SessionMessage(SessionMessageRole.ASSISTANT, sanitizeText(command.getAssistantAnswer()), Instant.now()));
        updatedMessages = trimRecentMessages(updatedMessages, properties.getRecentMessageLimit());

        snapshot.setRecentMessages(updatedMessages);
        snapshot.setTotalMessageCount(snapshot.getTotalMessageCount() + 2);

        boolean summaryUpdated = false;
        boolean fallbackUsed = false;
        if (shouldRefreshSummary(snapshot.getTotalMessageCount())) {
            try {
                String refreshedSummary = summaryProvider.summarize(new SessionSummaryCommand(
                    command.getQueryId(),
                    command.getTenantId(),
                    command.getKbId(),
                    command.getSessionId(),
                    sanitizeText(snapshot.getConversationSummary()),
                    extractMessageTexts(updatedMessages),
                    sanitizeList(snapshot.getLongTermPreferences()),
                    properties.getSummaryMaxTokens()
                ));
                snapshot.setConversationSummary(sanitizeText(refreshedSummary));
                summaryUpdated = true;
                log.info("会话摘要刷新完成 tenantId={} kbId={} sessionId={} queryId={} totalMessageCount={} summaryProvider={}",
                    command.getTenantId(),
                    command.getKbId(),
                    command.getSessionId(),
                    command.getQueryId(),
                    snapshot.getTotalMessageCount(),
                    summaryProvider.providerName()
                );
            } catch (Exception exception) {
                fallbackUsed = true;
                log.warn("会话摘要刷新失败，回退到旧摘要 tenantId={} kbId={} sessionId={} queryId={} totalMessageCount={} summaryProvider={} reason={}",
                    command.getTenantId(),
                    command.getKbId(),
                    command.getSessionId(),
                    command.getQueryId(),
                    snapshot.getTotalMessageCount(),
                    summaryProvider.providerName(),
                    exception.getMessage(),
                    exception
                );
            }
        }

        memoryProvider.saveSession(snapshot);
        log.info("会话轮次写入完成 tenantId={} kbId={} sessionId={} queryId={} totalMessageCount={} recentMessageCount={} summaryUpdated={} fallbackUsed={}",
            command.getTenantId(),
            command.getKbId(),
            command.getSessionId(),
            command.getQueryId(),
            snapshot.getTotalMessageCount(),
            snapshot.getRecentMessages().size(),
            summaryUpdated,
            fallbackUsed
        );

        return new SessionTurnResult(
            memoryProvider.providerName(),
            sanitizeText(snapshot.getConversationSummary()),
            extractMessageTexts(snapshot.getRecentMessages()),
            summaryUpdated,
            fallbackUsed
        );
    }

    /**
     * 判断是否需要触发摘要刷新。
     *
     * @param totalMessageCount 当前累计消息数
     * @return 是否触发摘要刷新
     */
    private boolean shouldRefreshSummary(int totalMessageCount) {
        return totalMessageCount >= properties.getSummaryTriggerMessageCount();
    }

    /**
     * 将消息对象列表转换为文本列表。
     *
     * @param messages 消息对象列表
     * @return 文本列表
     */
    private List<String> extractMessageTexts(List<SessionMessage> messages) {
        List<String> texts = new ArrayList<>();
        for (SessionMessage message : defaultMessages(messages)) {
            String content = sanitizeText(message.getContent());
            if (!content.isBlank()) {
                texts.add(content);
            }
        }
        return texts;
    }

    /**
     * 保证消息列表非空。
     *
     * @param messages 原始消息列表
     * @return 非空消息列表
     */
    private List<SessionMessage> defaultMessages(List<SessionMessage> messages) {
        return messages == null ? Collections.emptyList() : messages;
    }

    /**
     * 清洗长期偏好列表。
     *
     * @param values 原始偏好列表
     * @return 清洗后的偏好列表
     */
    private List<String> sanitizeList(List<String> values) {
        if (values == null || values.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> sanitizedValues = new ArrayList<>();
        for (String value : values) {
            String sanitized = sanitizeText(value);
            if (!sanitized.isBlank()) {
                sanitizedValues.add(sanitized);
            }
        }
        return sanitizedValues;
    }

    /**
     * 裁剪最近消息窗口，只保留配置允许的最新消息。
     *
     * @param messages 原始消息列表
     * @param limit 保留上限
     * @return 裁剪后的消息列表
     */
    private List<SessionMessage> trimRecentMessages(List<SessionMessage> messages, int limit) {
        if (limit <= 0 || messages.size() <= limit) {
            return messages;
        }
        return new ArrayList<>(messages.subList(messages.size() - limit, messages.size()));
    }

    /**
     * 清洗文本空白字符。
     *
     * @param text 原始文本
     * @return 清洗后的文本
     */
    private String sanitizeText(String text) {
        if (text == null) {
            return "";
        }
        return text.replaceAll("\\s+", " ").trim();
    }
}

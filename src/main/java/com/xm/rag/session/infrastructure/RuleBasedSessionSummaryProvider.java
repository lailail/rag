package com.xm.rag.session.infrastructure;

import com.xm.rag.session.application.SessionSummaryCommand;
import com.xm.rag.session.port.SessionSummaryProvider;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 基于规则的会话摘要默认实现。
 */
@Component
@ConditionalOnProperty(prefix = "rag.session", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RuleBasedSessionSummaryProvider implements SessionSummaryProvider {

    /**
     * 基于旧摘要和最近消息拼接新的摘要结果。
     *
     * @param command 摘要命令
     * @return 摘要文本
     */
    @Override
    public String summarize(SessionSummaryCommand command) {
        List<String> segments = new ArrayList<>();
        String previousSummary = sanitizeText(command.getPreviousSummary());
        if (!previousSummary.isBlank()) {
            segments.add("历史摘要: " + previousSummary);
        }
        for (String message : defaultMessages(command.getRecentMessages())) {
            String sanitized = sanitizeText(message);
            if (!sanitized.isBlank()) {
                segments.add(sanitized);
            }
        }
        String joinedSummary = sanitizeText(String.join("；", segments));
        return truncate(joinedSummary, command.getSummaryMaxTokens());
    }

    /**
     * 返回当前摘要提供方名称。
     *
     * @return 提供方名称
     */
    @Override
    public String providerName() {
        return "rule-based-summary";
    }

    /**
     * 保证消息列表非空。
     *
     * @param messages 原始消息列表
     * @return 非空消息列表
     */
    private List<String> defaultMessages(List<String> messages) {
        return messages == null ? List.of() : messages;
    }

    /**
     * 按最大长度裁剪摘要。
     *
     * @param text 原始摘要
     * @param maxLength 最大长度
     * @return 裁剪后的摘要
     */
    private String truncate(String text, int maxLength) {
        if (maxLength <= 0 || text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength);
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

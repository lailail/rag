package com.xm.rag.answer.infrastructure;

import com.xm.rag.answer.application.AnswerPromptCommand;
import com.xm.rag.answer.port.PromptTemplateProvider;
import com.xm.rag.retrieval.application.CompressedDocumentContext;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 基于规则的默认 Prompt 模板提供方。
 */
@Component
@ConditionalOnProperty(prefix = "rag.answer", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RuleBasedPromptTemplateProvider implements PromptTemplateProvider {

    /**
     * 渲染问答 Prompt。
     *
     * @param command Prompt 渲染命令
     * @return 渲染后的 Prompt 文本
     */
    @Override
    public String renderAnswerPrompt(AnswerPromptCommand command) {
        StringBuilder builder = new StringBuilder();
        builder.append("【Prompt版本】").append(command.getAnswerPromptVersion()).append('\n');
        builder.append("【系统约束】请严格基于提供的上下文回答；若依据不足，请明确说明资料不足；禁止编造引用。").append('\n');
        builder.append("【当前问题】").append(sanitizeText(command.getQuestion())).append('\n');

        String summary = sanitizeText(command.getConversationSummary());
        if (!summary.isBlank()) {
            builder.append("【会话摘要】").append(summary).append('\n');
        }

        List<String> preferences = defaultList(command.getLongTermPreferences());
        if (!preferences.isEmpty()) {
            builder.append("【长期偏好】").append(String.join("；", preferences)).append('\n');
        }

        List<String> recentMessages = defaultList(command.getRecentMessages());
        if (!recentMessages.isEmpty()) {
            builder.append("【最近消息】").append('\n');
            for (int index = 0; index < recentMessages.size(); index++) {
                builder.append(index + 1).append(". ").append(sanitizeText(recentMessages.get(index))).append('\n');
            }
        }

        builder.append("【检索上下文】").append('\n');
        for (CompressedDocumentContext context : defaultContexts(command.getCompressedContexts())) {
            builder.append("- documentId=").append(sanitizeText(context.getDocumentId()))
                .append(" sectionPaths=").append(String.join(" > ", defaultList(context.getSectionPaths())))
                .append(" chunkIds=").append(String.join(",", defaultList(context.getChunkIds())))
                .append(" content=").append(sanitizeText(context.getContentText()))
                .append('\n');
        }
        builder.append("【输出要求】使用中文回答，优先给出结论，再给出依据，不要输出不存在的文档或章节。");
        return builder.toString();
    }

    /**
     * 返回当前 Prompt 提供方名称。
     *
     * @return 提供方名称
     */
    @Override
    public String providerName() {
        return "rule-based-prompt";
    }

    /**
     * 返回非空字符串列表。
     *
     * @param values 原始字符串列表
     * @return 非空字符串列表
     */
    private List<String> defaultList(List<String> values) {
        return values == null ? List.of() : values;
    }

    /**
     * 返回非空上下文列表。
     *
     * @param contexts 原始上下文列表
     * @return 非空上下文列表
     */
    private List<CompressedDocumentContext> defaultContexts(List<CompressedDocumentContext> contexts) {
        return contexts == null ? List.of() : contexts;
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

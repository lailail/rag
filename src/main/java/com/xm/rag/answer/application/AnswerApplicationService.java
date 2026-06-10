package com.xm.rag.answer.application;

import com.xm.rag.answer.port.AnswerProvider;
import com.xm.rag.answer.port.PromptTemplateProvider;
import com.xm.rag.retrieval.application.CompressedDocumentContext;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 问答应用服务。
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "rag.answer", name = "enabled", havingValue = "true", matchIfMissing = true)
public class AnswerApplicationService {

    private final PromptTemplateProvider promptTemplateProvider;
    private final AnswerProvider answerProvider;
    private final AnswerProperties properties;

    /**
     * 构造问答应用服务。
     *
     * @param promptTemplateProvider Prompt 模板提供方
     * @param answerProvider 问答模型提供方
     * @param properties 问答配置
     */
    public AnswerApplicationService(PromptTemplateProvider promptTemplateProvider,
                                    AnswerProvider answerProvider,
                                    AnswerProperties properties) {
        this.promptTemplateProvider = promptTemplateProvider;
        this.answerProvider = answerProvider;
        this.properties = properties;
    }

    /**
     * 基于会话上下文和压缩结果生成答案。
     *
     * @param command 问答命令
     * @return 问答结果
     */
    public AnswerResult answer(AnswerCommand command) {
        log.info("开始执行问答链路 tenantId={} kbId={} sessionId={} queryId={} provider={} model={} promptVersion={} citationPromptVersion={}",
            command.getTenantId(),
            command.getKbId(),
            command.getSessionId(),
            command.getQueryId(),
            answerProvider.providerName(),
            properties.getModel(),
            properties.getAnswerPromptVersion(),
            properties.getCitationPromptVersion()
        );

        if (command.getCompressedContexts() == null || command.getCompressedContexts().isEmpty()) {
            log.warn("问答链路缺少可用上下文，直接回退无答案 tenantId={} kbId={} sessionId={} queryId={}",
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                command.getQueryId()
            );
            return buildNoAnswerResult(command, "no-answer-fallback", true);
        }

        try {
            String renderedPrompt = promptTemplateProvider.renderAnswerPrompt(buildAnswerPromptCommand(command));
            AnswerProviderResult providerResult = answerProvider.generate(new AnswerProviderRequest(
                command.getQueryId(),
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                renderedPrompt,
                properties.getModel(),
                properties.getAnswerPromptVersion()
            ));

            AnswerResult result = new AnswerResult(
                command.getQueryId(),
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                sanitizeText(providerResult.getAnswerText()),
                false,
                false,
                providerResult.getProvider(),
                providerResult.getModel(),
                properties.getAnswerPromptVersion(),
                properties.getCitationPromptVersion(),
                buildCitations(command.getCompressedContexts())
            );

            log.info("问答链路执行完成 tenantId={} kbId={} sessionId={} queryId={} provider={} model={} answerLength={} citationCount={}",
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                command.getQueryId(),
                result.getProvider(),
                result.getModel(),
                result.getAnswerText().length(),
                result.getCitations().size()
            );
            return result;
        } catch (Exception exception) {
            log.warn("问答链路执行失败，回退到无答案结果 tenantId={} kbId={} sessionId={} queryId={} provider={} model={} reason={}",
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                command.getQueryId(),
                answerProvider.providerName(),
                properties.getModel(),
                exception.getMessage(),
                exception
            );
            return buildNoAnswerResult(command, answerProvider.providerName(), true);
        }
    }

    /**
     * 构造 Prompt 渲染命令。
     *
     * @param command 问答命令
     * @return Prompt 渲染命令
     */
    private AnswerPromptCommand buildAnswerPromptCommand(AnswerCommand command) {
        return new AnswerPromptCommand(
            command.getQueryId(),
            command.getTenantId(),
            command.getKbId(),
            command.getSessionId(),
            properties.getAnswerPromptVersion(),
            sanitizeText(command.getQuestion()),
            sanitizeList(command.getRecentMessages()),
            sanitizeText(command.getConversationSummary()),
            sanitizeList(command.getLongTermPreferences()),
            defaultContexts(command.getCompressedContexts())
        );
    }

    /**
     * 构造统一无答案回退结果。
     *
     * @param command 问答命令
     * @param provider 提供方名称
     * @param fallbackUsed 是否发生回退
     * @return 无答案结果
     */
    private AnswerResult buildNoAnswerResult(AnswerCommand command, String provider, boolean fallbackUsed) {
        return new AnswerResult(
            command.getQueryId(),
            command.getTenantId(),
            command.getKbId(),
            command.getSessionId(),
            properties.getNoAnswerText(),
            true,
            fallbackUsed,
            provider,
            properties.getModel(),
            properties.getAnswerPromptVersion(),
            properties.getCitationPromptVersion(),
            Collections.emptyList()
        );
    }

    /**
     * 将压缩上下文映射为统一引用结果。
     *
     * @param contexts 压缩后的文档上下文
     * @return 引用结果列表
     */
    private List<AnswerCitation> buildCitations(List<CompressedDocumentContext> contexts) {
        List<AnswerCitation> citations = new ArrayList<>();
        for (CompressedDocumentContext context : defaultContexts(contexts)) {
            citations.add(new AnswerCitation(
                sanitizeText(context.getDocumentId()),
                sanitizeText(context.getFileName()),
                defaultStringList(context.getChunkIds()),
                defaultStringList(context.getSectionPaths()),
                buildSnippet(context.getContentText())
            ));
        }
        return citations;
    }

    /**
     * 生成引用片段摘要。
     *
     * @param contentText 原始上下文正文
     * @return 引用片段
     */
    private String buildSnippet(String contentText) {
        String sanitized = sanitizeText(contentText);
        if (sanitized.length() <= 160) {
            return sanitized;
        }
        return sanitized.substring(0, 160).trim() + "...";
    }

    /**
     * 返回非空上下文列表。
     *
     * @param contexts 原始上下文列表
     * @return 非空上下文列表
     */
    private List<CompressedDocumentContext> defaultContexts(List<CompressedDocumentContext> contexts) {
        return contexts == null ? Collections.emptyList() : contexts;
    }

    /**
     * 返回非空字符串列表。
     *
     * @param values 原始字符串列表
     * @return 非空字符串列表
     */
    private List<String> defaultStringList(List<String> values) {
        return values == null ? Collections.emptyList() : new ArrayList<>(values);
    }

    /**
     * 清洗字符串列表。
     *
     * @param values 原始字符串列表
     * @return 清洗后的字符串列表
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

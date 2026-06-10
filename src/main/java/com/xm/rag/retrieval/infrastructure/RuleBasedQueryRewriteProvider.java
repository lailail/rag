package com.xm.rag.retrieval.infrastructure;

import com.xm.rag.retrieval.application.QueryRewriteCommand;
import com.xm.rag.retrieval.application.QueryRewriteResult;
import com.xm.rag.retrieval.domain.RetrievalFilter;
import com.xm.rag.retrieval.port.QueryRewriteProvider;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 基于规则的 Query Rewrite 默认实现。
 */
@Component
@ConditionalOnProperty(prefix = "rag.retrieval", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RuleBasedQueryRewriteProvider implements QueryRewriteProvider {

    /**
     * 文件名提取正则。
     */
    private static final Pattern FILE_NAME_PATTERN = Pattern.compile(
        "([0-9A-Za-z\\u4e00-\\u9fa5_\\-]+\\.(pdf|doc|docx|txt|md|csv|xls|xlsx|ppt|pptx))",
        Pattern.CASE_INSENSITIVE
    );

    /**
     * 文档标识提取正则。
     */
    private static final Pattern DOCUMENT_ID_PATTERN = Pattern.compile("\\b(doc-[0-9A-Za-z_-]+)\\b");

    /**
     * 常见章节路径提取正则。
     */
    private static final Pattern SECTION_PATH_PATTERN = Pattern.compile("(第[一二三四五六七八九十百千万0-9]+[章节篇部分])");

    /**
     * 指代型问句关键词。
     */
    private static final List<String> REFERENTIAL_TOKENS = List.of("这个", "这个文档", "这份文档", "它", "上述", "上面", "前面", "其中", "该文档");

    @Override
    public QueryRewriteResult rewrite(QueryRewriteCommand command) {
        String sanitizedQuestion = sanitizeText(command.getQuestion());
        String searchQuery = buildSearchQuery(command, sanitizedQuestion);

        RetrievalFilter extractedFilters = new RetrievalFilter();
        extractedFilters.setTenantId(command.getTenantId());
        extractedFilters.setKbId(command.getKbId());
        extractedFilters.setDocumentIds(extractDocumentIds(command));
        extractedFilters.setFileNames(extractFileNames(command));
        extractedFilters.setSectionPaths(extractSectionPaths(command));

        return new QueryRewriteResult(searchQuery, extractedFilters, false, providerName());
    }

    @Override
    public String providerName() {
        return "rule-based";
    }

    /**
     * 构造最终检索查询。
     *
     * @param command 改写命令
     * @param sanitizedQuestion 清洗后的问题
     * @return 检索查询
     */
    private String buildSearchQuery(QueryRewriteCommand command, String sanitizedQuestion) {
        if (sanitizedQuestion.isBlank()) {
            throw new IllegalArgumentException("用户问题不能为空");
        }

        // 当问题包含强指代时，优先拼接最近对话或会话摘要，补齐缺失上下文。
        if (containsReferentialToken(sanitizedQuestion)) {
            String recentContext = extractLatestContext(command.getRecentMessages());
            if (!recentContext.isBlank()) {
                return sanitizeText(recentContext + " " + sanitizedQuestion);
            }
            String conversationSummary = sanitizeText(command.getConversationSummary());
            if (!conversationSummary.isBlank()) {
                return sanitizeText(conversationSummary + " " + sanitizedQuestion);
            }
        }
        return sanitizedQuestion;
    }

    /**
     * 从命令中提取文档标识列表。
     *
     * @param command 改写命令
     * @return 文档标识列表
     */
    private List<String> extractDocumentIds(QueryRewriteCommand command) {
        return extractPatternValues(buildExtractionCorpus(command), DOCUMENT_ID_PATTERN);
    }

    /**
     * 从命令中提取文件名列表。
     *
     * @param command 改写命令
     * @return 文件名列表
     */
    private List<String> extractFileNames(QueryRewriteCommand command) {
        return extractPatternValues(buildExtractionCorpus(command), FILE_NAME_PATTERN);
    }

    /**
     * 从命令中提取章节路径列表。
     *
     * @param command 改写命令
     * @return 章节路径列表
     */
    private List<String> extractSectionPaths(QueryRewriteCommand command) {
        return extractPatternValues(buildExtractionCorpus(command), SECTION_PATH_PATTERN);
    }

    /**
     * 构造过滤条件抽取语料。
     *
     * @param command 改写命令
     * @return 合并后的文本语料
     */
    private String buildExtractionCorpus(QueryRewriteCommand command) {
        List<String> parts = new ArrayList<>();
        parts.add(command.getQuestion());
        parts.add(command.getConversationSummary());
        if (command.getRecentMessages() != null) {
            parts.addAll(command.getRecentMessages());
        }
        return sanitizeText(String.join(" ", parts));
    }

    /**
     * 提取最近一条可用上下文。
     *
     * @param recentMessages 最近对话
     * @return 最近一条上下文
     */
    private String extractLatestContext(List<String> recentMessages) {
        if (recentMessages == null || recentMessages.isEmpty()) {
            return "";
        }
        for (int index = recentMessages.size() - 1; index >= 0; index--) {
            String candidate = sanitizeText(recentMessages.get(index));
            if (!candidate.isBlank()) {
                return candidate;
            }
        }
        return "";
    }

    /**
     * 判断问题是否包含强指代词。
     *
     * @param sanitizedQuestion 清洗后的问题
     * @return 是否包含强指代词
     */
    private boolean containsReferentialToken(String sanitizedQuestion) {
        String normalized = sanitizedQuestion.toLowerCase(Locale.ROOT);
        for (String token : REFERENTIAL_TOKENS) {
            if (normalized.contains(token.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    /**
     * 基于正则提取去重后的值。
     *
     * @param source 源文本
     * @param pattern 提取正则
     * @return 去重后的提取结果
     */
    private List<String> extractPatternValues(String source, Pattern pattern) {
        Set<String> values = new LinkedHashSet<>();
        Matcher matcher = pattern.matcher(source);
        while (matcher.find()) {
            values.add(matcher.group(1));
        }
        return new ArrayList<>(values);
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

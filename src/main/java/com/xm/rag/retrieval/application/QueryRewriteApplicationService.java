package com.xm.rag.retrieval.application;

import com.xm.rag.retrieval.domain.RetrievalFilter;
import com.xm.rag.retrieval.port.QueryRewriteProvider;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * Query Rewrite 应用服务。
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "rag.retrieval", name = "enabled", havingValue = "true", matchIfMissing = true)
public class QueryRewriteApplicationService {

    private final QueryRewriteProvider queryRewriteProvider;
    private final RetrievalProperties properties;

    /**
     * 构造 Query Rewrite 应用服务。
     *
     * @param queryRewriteProvider Query Rewrite 提供方
     * @param properties 检索配置
     */
    public QueryRewriteApplicationService(QueryRewriteProvider queryRewriteProvider,
                                          RetrievalProperties properties) {
        this.queryRewriteProvider = queryRewriteProvider;
        this.properties = properties;
    }

    /**
     * 执行 Query Rewrite，并合并最小过滤条件。
     *
     * @param command 改写命令
     * @return 改写结果
     */
    public QueryRewriteResult rewrite(QueryRewriteCommand command) {
        if (!properties.isRewriteEnabled()) {
            log.info("开始执行 Query Rewrite tenantId={} kbId={} sessionId={} queryId={} rewriteEnabled={}",
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                command.getQueryId(),
                false
            );
            QueryRewriteResult fallbackResult = buildFallbackResult(command, "rewrite-disabled");
            log.info("Query Rewrite 已关闭，直接回退原始问题 tenantId={} kbId={} sessionId={} queryId={} searchQuery={}",
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                command.getQueryId(),
                fallbackResult.getSearchQuery()
            );
            return fallbackResult;
        }

        log.info("开始执行 Query Rewrite tenantId={} kbId={} sessionId={} queryId={} rewriteEnabled={} provider={}",
            command.getTenantId(),
            command.getKbId(),
            command.getSessionId(),
            command.getQueryId(),
            true,
            queryRewriteProvider.providerName()
        );

        try {
            QueryRewriteResult providerResult = queryRewriteProvider.rewrite(command);
            String searchQuery = sanitizeText(providerResult.getSearchQuery());
            if (searchQuery.isBlank()) {
                throw new IllegalStateException("改写结果为空");
            }

            RetrievalFilter mergedFilter = mergeFilters(command, providerResult.getFilters());
            QueryRewriteResult result = new QueryRewriteResult(
                searchQuery,
                mergedFilter,
                false,
                queryRewriteProvider.providerName()
            );

            log.info(
                "Query Rewrite 执行完成 tenantId={} kbId={} sessionId={} queryId={} provider={} fallbackUsed={} searchQuery={} documentFilterCount={} fileNameFilterCount={} sectionPathFilterCount={}",
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                command.getQueryId(),
                result.getProvider(),
                result.isFallbackUsed(),
                result.getSearchQuery(),
                sizeOf(result.getFilters().getDocumentIds()),
                sizeOf(result.getFilters().getFileNames()),
                sizeOf(result.getFilters().getSectionPaths())
            );
            return result;
        } catch (Exception exception) {
            QueryRewriteResult fallbackResult = buildFallbackResult(command, queryRewriteProvider.providerName());
            log.warn(
                "Query Rewrite 执行失败，回退到原始问题 tenantId={} kbId={} sessionId={} queryId={} provider={} reason={}",
                command.getTenantId(),
                command.getKbId(),
                command.getSessionId(),
                command.getQueryId(),
                queryRewriteProvider.providerName(),
                exception.getMessage(),
                exception
            );
            return fallbackResult;
        }
    }

    /**
     * 构造回退结果。
     *
     * @param command 改写命令
     * @param provider 提供方标识
     * @return 回退结果
     */
    private QueryRewriteResult buildFallbackResult(QueryRewriteCommand command, String provider) {
        return new QueryRewriteResult(
            sanitizeText(command.getQuestion()),
            mergeFilters(command, null),
            true,
            provider
        );
    }

    /**
     * 合并显式过滤条件与提供方抽取结果，并强制覆盖租户与知识库边界。
     *
     * @param command 改写命令
     * @param providerFilter 提供方输出过滤条件
     * @return 合并后的过滤条件
     */
    private RetrievalFilter mergeFilters(QueryRewriteCommand command, RetrievalFilter providerFilter) {
        RetrievalFilter mergedFilter = new RetrievalFilter();

        // 检索边界始终由上游命令强制给定，不能信任 provider 回传值覆盖租户边界。
        mergedFilter.setTenantId(command.getTenantId());
        mergedFilter.setKbId(command.getKbId());
        mergedFilter.setDocumentIds(mergeList(
            command.getExplicitFilters() == null ? null : command.getExplicitFilters().getDocumentIds(),
            providerFilter == null ? null : providerFilter.getDocumentIds()
        ));
        mergedFilter.setFileNames(mergeList(
            command.getExplicitFilters() == null ? null : command.getExplicitFilters().getFileNames(),
            providerFilter == null ? null : providerFilter.getFileNames()
        ));
        mergedFilter.setSectionPaths(mergeList(
            command.getExplicitFilters() == null ? null : command.getExplicitFilters().getSectionPaths(),
            providerFilter == null ? null : providerFilter.getSectionPaths()
        ));
        return mergedFilter;
    }

    /**
     * 合并并去重列表。
     *
     * @param first 第一组数据
     * @param second 第二组数据
     * @return 去重后的列表
     */
    private List<String> mergeList(List<String> first, List<String> second) {
        Set<String> values = new LinkedHashSet<>();
        appendNonBlankValues(values, first);
        appendNonBlankValues(values, second);
        return new ArrayList<>(values);
    }

    /**
     * 追加非空白值。
     *
     * @param target 目标集合
     * @param values 待追加值
     */
    private void appendNonBlankValues(Set<String> target, List<String> values) {
        if (values == null) {
            return;
        }
        for (String value : values) {
            String sanitized = sanitizeText(value);
            if (!sanitized.isBlank()) {
                target.add(sanitized);
            }
        }
    }

    /**
     * 计算列表大小，兼容空值。
     *
     * @param values 列表
     * @return 大小
     */
    private int sizeOf(List<String> values) {
        return values == null ? 0 : values.size();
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

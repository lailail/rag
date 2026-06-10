package com.xm.rag.retrieval.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.xm.rag.retrieval.application.QueryRewriteCommand;
import com.xm.rag.retrieval.application.QueryRewriteResult;
import org.junit.jupiter.api.Test;

/**
 * 规则版 Query Rewrite Provider 测试。
 */
class RuleBasedQueryRewriteProviderTest {

    /**
     * 验证规则版 Provider 会补入会话上下文并提取基础过滤条件。
     */
    @Test
    void shouldUseConversationContextAndExtractFilters() {
        RuleBasedQueryRewriteProvider provider = new RuleBasedQueryRewriteProvider();

        QueryRewriteResult result = provider.rewrite(new QueryRewriteCommand(
            "query-1",
            "tenant-a",
            "kb-a",
            "session-1",
            "它在第六章里怎么说？",
            java.util.List.of("请查看 annual-report.pdf 的重点内容"),
            "当前讨论 doc-2024-01 年报摘要",
            null
        ));

        assertThat(result.getProvider()).isEqualTo("rule-based");
        assertThat(result.isFallbackUsed()).isFalse();
        assertThat(result.getSearchQuery()).contains("annual-report.pdf");
        assertThat(result.getSearchQuery()).contains("它在第六章里怎么说？");
        assertThat(result.getFilters().getTenantId()).isEqualTo("tenant-a");
        assertThat(result.getFilters().getKbId()).isEqualTo("kb-a");
        assertThat(result.getFilters().getDocumentIds()).containsExactly("doc-2024-01");
        assertThat(result.getFilters().getFileNames()).containsExactly("annual-report.pdf");
        assertThat(result.getFilters().getSectionPaths()).containsExactly("第六章");
    }
}

package com.xm.rag.retrieval.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.xm.rag.retrieval.domain.RetrievalFilter;
import com.xm.rag.retrieval.port.QueryRewriteProvider;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Query Rewrite 应用服务测试。
 */
class QueryRewriteApplicationServiceTest {

    /**
     * 验证应用服务会合并提供方结果与显式过滤条件。
     */
    @Test
    void shouldRewriteQueryAndMergeExplicitFilters() {
        QueryRewriteProvider provider = mock(QueryRewriteProvider.class);
        RetrievalProperties properties = new RetrievalProperties();
        QueryRewriteApplicationService service = new QueryRewriteApplicationService(provider, properties);

        QueryRewriteCommand command = new QueryRewriteCommand(
            "query-1",
            "tenant-a",
            "kb-a",
            "session-1",
            "帮我看一下这个文档的风险提示",
            List.of("我们刚才在看 annual-report.pdf"),
            "当前会话聚焦年度报告风险部分",
            new RetrievalFilter("tenant-x", "kb-x", List.of("doc-1"), List.of("annual-report.pdf"), List.of("第一章"))
        );
        when(provider.providerName()).thenReturn("mock-provider");
        when(provider.rewrite(command)).thenReturn(new QueryRewriteResult(
            "annual report 风险提示",
            new RetrievalFilter("tenant-y", "kb-y", List.of("doc-2"), List.of("risk.pdf"), List.of("第二章")),
            false,
            "mock-provider"
        ));

        QueryRewriteResult result = service.rewrite(command);

        assertThat(result.isFallbackUsed()).isFalse();
        assertThat(result.getProvider()).isEqualTo("mock-provider");
        assertThat(result.getSearchQuery()).isEqualTo("annual report 风险提示");
        assertThat(result.getFilters().getTenantId()).isEqualTo("tenant-a");
        assertThat(result.getFilters().getKbId()).isEqualTo("kb-a");
        assertThat(result.getFilters().getDocumentIds()).containsExactly("doc-1", "doc-2");
        assertThat(result.getFilters().getFileNames()).containsExactly("annual-report.pdf", "risk.pdf");
        assertThat(result.getFilters().getSectionPaths()).containsExactly("第一章", "第二章");
        verify(provider).rewrite(command);
    }

    /**
     * 验证改写失败时会回退到原始问题并保留最小过滤条件。
     */
    @Test
    void shouldFallbackToOriginalQuestionWhenProviderThrowsException() {
        QueryRewriteProvider provider = mock(QueryRewriteProvider.class);
        RetrievalProperties properties = new RetrievalProperties();
        QueryRewriteApplicationService service = new QueryRewriteApplicationService(provider, properties);

        QueryRewriteCommand command = new QueryRewriteCommand(
            "query-2",
            "tenant-a",
            "kb-a",
            "session-2",
            "它里面关于审计意见是怎么说的？",
            List.of("请看 annual-report.pdf", "重点关注第六章"),
            "讨论年报和审计意见",
            null
        );
        when(provider.providerName()).thenReturn("mock-provider");
        when(provider.rewrite(command)).thenThrow(new IllegalStateException("provider unavailable"));

        QueryRewriteResult result = service.rewrite(command);

        assertThat(result.isFallbackUsed()).isTrue();
        assertThat(result.getProvider()).isEqualTo("mock-provider");
        assertThat(result.getSearchQuery()).isEqualTo("它里面关于审计意见是怎么说的？");
        assertThat(result.getFilters().getTenantId()).isEqualTo("tenant-a");
        assertThat(result.getFilters().getKbId()).isEqualTo("kb-a");
        assertThat(result.getFilters().getDocumentIds()).isEmpty();
        assertThat(result.getFilters().getFileNames()).isEmpty();
        assertThat(result.getFilters().getSectionPaths()).isEmpty();
    }

    /**
     * 验证关闭改写开关时不会调用提供方。
     */
    @Test
    void shouldBypassProviderWhenRewriteDisabled() {
        QueryRewriteProvider provider = mock(QueryRewriteProvider.class);
        RetrievalProperties properties = new RetrievalProperties();
        properties.setRewriteEnabled(false);
        QueryRewriteApplicationService service = new QueryRewriteApplicationService(provider, properties);

        QueryRewriteCommand command = new QueryRewriteCommand(
            "query-3",
            "tenant-a",
            "kb-a",
            "session-3",
            "请总结这个文档",
            List.of(),
            null,
            null
        );
        when(provider.providerName()).thenReturn("mock-provider");

        QueryRewriteResult result = service.rewrite(command);

        assertThat(result.isFallbackUsed()).isTrue();
        assertThat(result.getSearchQuery()).isEqualTo("请总结这个文档");
        assertThat(result.getFilters().getTenantId()).isEqualTo("tenant-a");
        assertThat(result.getFilters().getKbId()).isEqualTo("kb-a");
        verifyNoInteractions(provider);
    }
}

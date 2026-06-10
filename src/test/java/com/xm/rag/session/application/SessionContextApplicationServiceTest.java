package com.xm.rag.session.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xm.rag.session.domain.SessionMessage;
import com.xm.rag.session.domain.SessionMessageRole;
import com.xm.rag.session.domain.SessionSnapshot;
import com.xm.rag.session.port.SessionMemoryProvider;
import com.xm.rag.session.port.SessionSummaryProvider;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * 会话上下文应用服务测试。
 */
class SessionContextApplicationServiceTest {

    /**
     * 验证会按会话标识装载最近消息、摘要和长期偏好。
     */
    @Test
    void shouldLoadSessionContextFromProvider() {
        SessionMemoryProvider memoryProvider = mock(SessionMemoryProvider.class);
        SessionSummaryProvider summaryProvider = mock(SessionSummaryProvider.class);
        SessionMemoryProperties properties = new SessionMemoryProperties();
        SessionContextApplicationService service = new SessionContextApplicationService(
            memoryProvider,
            summaryProvider,
            properties
        );

        when(memoryProvider.providerName()).thenReturn("agentscope-java");
        when(memoryProvider.loadOrCreateSession("tenant-a", "kb-a", "session-1")).thenReturn(new SessionSnapshot(
            "tenant-a",
            "kb-a",
            "session-1",
            List.of(
                new SessionMessage(SessionMessageRole.USER, "上一轮问题", Instant.parse("2026-06-10T10:00:00Z")),
                new SessionMessage(SessionMessageRole.ASSISTANT, "上一轮回答", Instant.parse("2026-06-10T10:00:05Z"))
            ),
            "当前会话聚焦制度A的风险条款",
            List.of("偏好简洁回答"),
            2
        ));

        SessionContextResult result = service.loadContext(new SessionContextCommand(
            "query-1",
            "tenant-a",
            "kb-a",
            "session-1",
            "继续解释第二条"
        ));

        assertThat(result.getProvider()).isEqualTo("agentscope-java");
        assertThat(result.getRecentMessages()).containsExactly("上一轮问题", "上一轮回答");
        assertThat(result.getConversationSummary()).isEqualTo("当前会话聚焦制度A的风险条款");
        assertThat(result.getLongTermPreferences()).containsExactly("偏好简洁回答");
        assertThat(result.isFallbackUsed()).isFalse();
    }

    /**
     * 验证当消息数达到阈值时，会触发摘要刷新并回写会话。
     */
    @Test
    void shouldRefreshSummaryWhenMessageCountReachesThreshold() {
        SessionMemoryProvider memoryProvider = mock(SessionMemoryProvider.class);
        SessionSummaryProvider summaryProvider = mock(SessionSummaryProvider.class);
        SessionMemoryProperties properties = new SessionMemoryProperties();
        properties.setRecentMessageLimit(5);
        properties.setSummaryTriggerMessageCount(6);
        SessionContextApplicationService service = new SessionContextApplicationService(
            memoryProvider,
            summaryProvider,
            properties
        );

        SessionSnapshot snapshot = new SessionSnapshot(
            "tenant-a",
            "kb-a",
            "session-1",
            List.of(
                new SessionMessage(SessionMessageRole.USER, "问题1", Instant.parse("2026-06-10T10:00:00Z")),
                new SessionMessage(SessionMessageRole.ASSISTANT, "回答1", Instant.parse("2026-06-10T10:00:05Z")),
                new SessionMessage(SessionMessageRole.USER, "问题2", Instant.parse("2026-06-10T10:01:00Z")),
                new SessionMessage(SessionMessageRole.ASSISTANT, "回答2", Instant.parse("2026-06-10T10:01:05Z"))
            ),
            "旧摘要",
            List.of("偏好图表"),
            4
        );
        when(memoryProvider.loadOrCreateSession("tenant-a", "kb-a", "session-1")).thenReturn(snapshot);
        when(summaryProvider.providerName()).thenReturn("rule-based-summary");
        when(summaryProvider.summarize(any(SessionSummaryCommand.class))).thenReturn("新摘要");

        SessionTurnResult result = service.recordTurn(new SessionTurnCommand(
            "query-2",
            "tenant-a",
            "kb-a",
            "session-1",
            "继续追问",
            "补充说明"
        ));

        assertThat(result.isSummaryUpdated()).isTrue();
        assertThat(result.getConversationSummary()).isEqualTo("新摘要");
        assertThat(result.isFallbackUsed()).isFalse();
        verify(memoryProvider).saveSession(any(SessionSnapshot.class));
        verify(summaryProvider).summarize(any(SessionSummaryCommand.class));
    }

    /**
     * 验证摘要刷新失败时，不会阻断主链路，并保留旧摘要。
     */
    @Test
    void shouldFallbackToExistingSummaryWhenSummaryRefreshFails() {
        SessionMemoryProvider memoryProvider = mock(SessionMemoryProvider.class);
        SessionSummaryProvider summaryProvider = mock(SessionSummaryProvider.class);
        SessionMemoryProperties properties = new SessionMemoryProperties();
        properties.setSummaryTriggerMessageCount(2);
        SessionContextApplicationService service = new SessionContextApplicationService(
            memoryProvider,
            summaryProvider,
            properties
        );

        SessionSnapshot snapshot = new SessionSnapshot(
            "tenant-a",
            "kb-a",
            "session-1",
            List.of(),
            "稳定旧摘要",
            List.of(),
            0
        );
        when(memoryProvider.loadOrCreateSession("tenant-a", "kb-a", "session-1")).thenReturn(snapshot);
        when(summaryProvider.providerName()).thenReturn("rule-based-summary");
        when(summaryProvider.summarize(any(SessionSummaryCommand.class))).thenThrow(new IllegalStateException("summary unavailable"));

        SessionTurnResult result = service.recordTurn(new SessionTurnCommand(
            "query-3",
            "tenant-a",
            "kb-a",
            "session-1",
            "问题",
            "回答"
        ));

        assertThat(result.isSummaryUpdated()).isFalse();
        assertThat(result.getConversationSummary()).isEqualTo("稳定旧摘要");
        assertThat(result.isFallbackUsed()).isTrue();
        verify(memoryProvider).saveSession(any(SessionSnapshot.class));
    }
}

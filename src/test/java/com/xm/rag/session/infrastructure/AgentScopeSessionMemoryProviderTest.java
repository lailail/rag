package com.xm.rag.session.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.xm.rag.session.domain.SessionMessage;
import com.xm.rag.session.domain.SessionMessageRole;
import com.xm.rag.session.domain.SessionSnapshot;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * AgentScope 会话提供方测试。
 */
class AgentScopeSessionMemoryProviderTest {

    /**
     * 验证首次装载时会创建空会话快照。
     */
    @Test
    void shouldCreateEmptySessionWhenSessionDoesNotExist() {
        AgentScopeSessionMemoryProvider provider = new AgentScopeSessionMemoryProvider();

        SessionSnapshot snapshot = provider.loadOrCreateSession("tenant-a", "kb-a", "session-1");

        assertThat(provider.providerName()).isEqualTo("agentscope-java");
        assertThat(snapshot.getTenantId()).isEqualTo("tenant-a");
        assertThat(snapshot.getKbId()).isEqualTo("kb-a");
        assertThat(snapshot.getSessionId()).isEqualTo("session-1");
        assertThat(snapshot.getRecentMessages()).isEmpty();
        assertThat(snapshot.getLongTermPreferences()).isEmpty();
        assertThat(snapshot.getConversationSummary()).isBlank();
        assertThat(snapshot.getTotalMessageCount()).isZero();
    }

    /**
     * 验证回写后可以再次按同一会话取回内容。
     */
    @Test
    void shouldReturnSavedSessionSnapshot() {
        AgentScopeSessionMemoryProvider provider = new AgentScopeSessionMemoryProvider();
        SessionSnapshot snapshot = new SessionSnapshot(
            "tenant-a",
            "kb-a",
            "session-1",
            List.of(new SessionMessage(SessionMessageRole.USER, "你好", Instant.parse("2026-06-10T10:00:00Z"))),
            "会话摘要",
            List.of("偏好简洁"),
            1
        );

        provider.saveSession(snapshot);

        SessionSnapshot reloaded = provider.loadOrCreateSession("tenant-a", "kb-a", "session-1");
        assertThat(reloaded.getRecentMessages()).hasSize(1);
        assertThat(reloaded.getConversationSummary()).isEqualTo("会话摘要");
        assertThat(reloaded.getLongTermPreferences()).containsExactly("偏好简洁");
        assertThat(reloaded.getTotalMessageCount()).isEqualTo(1);
    }
}

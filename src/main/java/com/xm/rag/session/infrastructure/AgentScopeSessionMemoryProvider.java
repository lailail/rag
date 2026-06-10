package com.xm.rag.session.infrastructure;

import com.xm.rag.session.domain.SessionSnapshot;
import com.xm.rag.session.port.SessionMemoryProvider;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * AgentScope Java 会话记忆提供方骨架实现。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "rag.session", name = "enabled", havingValue = "true", matchIfMissing = true)
public class AgentScopeSessionMemoryProvider implements SessionMemoryProvider {

    /**
     * 会话快照内存存储。
     */
    private final Map<String, SessionSnapshot> sessionStore = new ConcurrentHashMap<>();

    /**
     * 按会话维度装载或创建会话快照。
     *
     * @param tenantId 租户标识
     * @param kbId 知识库标识
     * @param sessionId 会话标识
     * @return 会话快照
     */
    @Override
    public SessionSnapshot loadOrCreateSession(String tenantId, String kbId, String sessionId) {
        String storeKey = buildStoreKey(tenantId, kbId, sessionId);
        SessionSnapshot snapshot = sessionStore.computeIfAbsent(storeKey, key -> {
            log.info("首次创建会话快照 tenantId={} kbId={} sessionId={} provider={}",
                tenantId,
                kbId,
                sessionId,
                providerName()
            );
            return new SessionSnapshot(
                tenantId,
                kbId,
                sessionId,
                new ArrayList<>(),
                "",
                new ArrayList<>(),
                0
            );
        });

        log.info("装载会话快照 tenantId={} kbId={} sessionId={} provider={} totalMessageCount={}",
            tenantId,
            kbId,
            sessionId,
            providerName(),
            snapshot.getTotalMessageCount()
        );
        return cloneSnapshot(snapshot);
    }

    /**
     * 保存最新会话快照。
     *
     * @param snapshot 会话快照
     */
    @Override
    public void saveSession(SessionSnapshot snapshot) {
        String storeKey = buildStoreKey(snapshot.getTenantId(), snapshot.getKbId(), snapshot.getSessionId());
        sessionStore.put(storeKey, cloneSnapshot(snapshot));
        log.info("保存会话快照 tenantId={} kbId={} sessionId={} provider={} totalMessageCount={} recentMessageCount={}",
            snapshot.getTenantId(),
            snapshot.getKbId(),
            snapshot.getSessionId(),
            providerName(),
            snapshot.getTotalMessageCount(),
            snapshot.getRecentMessages() == null ? 0 : snapshot.getRecentMessages().size()
        );
    }

    /**
     * 返回当前会话记忆提供方名称。
     *
     * @return 提供方名称
     */
    @Override
    public String providerName() {
        return "agentscope-java";
    }

    /**
     * 构造会话存储键。
     *
     * @param tenantId 租户标识
     * @param kbId 知识库标识
     * @param sessionId 会话标识
     * @return 存储键
     */
    private String buildStoreKey(String tenantId, String kbId, String sessionId) {
        return tenantId + "::" + kbId + "::" + sessionId;
    }

    /**
     * 复制会话快照，避免上层直接修改内存态引用。
     *
     * @param snapshot 原始快照
     * @return 复制后的快照
     */
    private SessionSnapshot cloneSnapshot(SessionSnapshot snapshot) {
        return new SessionSnapshot(
            snapshot.getTenantId(),
            snapshot.getKbId(),
            snapshot.getSessionId(),
            snapshot.getRecentMessages() == null ? new ArrayList<>() : new ArrayList<>(snapshot.getRecentMessages()),
            snapshot.getConversationSummary(),
            snapshot.getLongTermPreferences() == null ? new ArrayList<>() : new ArrayList<>(snapshot.getLongTermPreferences()),
            snapshot.getTotalMessageCount()
        );
    }
}

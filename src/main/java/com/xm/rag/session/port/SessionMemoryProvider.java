package com.xm.rag.session.port;

import com.xm.rag.session.domain.SessionSnapshot;

/**
 * 会话记忆提供方接口。
 */
public interface SessionMemoryProvider {

    /**
     * 按租户、知识库和会话标识装载会话快照；不存在时创建空会话。
     *
     * @param tenantId 租户标识
     * @param kbId 知识库标识
     * @param sessionId 会话标识
     * @return 会话快照
     */
    SessionSnapshot loadOrCreateSession(String tenantId, String kbId, String sessionId);

    /**
     * 持久化会话快照。
     *
     * @param snapshot 会话快照
     */
    void saveSession(SessionSnapshot snapshot);

    /**
     * 返回当前提供方名称。
     *
     * @return 提供方名称
     */
    String providerName();
}

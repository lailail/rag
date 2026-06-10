package com.xm.rag.session.domain;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 会话快照对象。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SessionSnapshot {

    /**
     * 租户标识。
     */
    private String tenantId;

    /**
     * 知识库标识。
     */
    private String kbId;

    /**
     * 会话标识。
     */
    private String sessionId;

    /**
     * 最近保留的会话消息列表。
     */
    private List<SessionMessage> recentMessages;

    /**
     * 当前会话摘要。
     */
    private String conversationSummary;

    /**
     * 当前会话关联的长期偏好列表。
     */
    private List<String> longTermPreferences;

    /**
     * 当前会话累计消息总数。
     */
    private int totalMessageCount;
}

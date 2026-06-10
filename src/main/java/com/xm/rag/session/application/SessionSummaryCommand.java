package com.xm.rag.session.application;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 会话摘要生成命令。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SessionSummaryCommand {

    /**
     * 查询唯一标识。
     */
    private String queryId;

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
     * 摘要刷新前的旧摘要。
     */
    private String previousSummary;

    /**
     * 参与本次摘要生成的最近消息文本。
     */
    private List<String> recentMessages;

    /**
     * 长期偏好列表。
     */
    private List<String> longTermPreferences;

    /**
     * 本次摘要允许使用的最大 token 数。
     */
    private int summaryMaxTokens;
}

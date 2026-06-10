package com.xm.rag.session.application;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 会话上下文装载结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SessionContextResult {

    /**
     * 当前使用的会话提供方名称。
     */
    private String provider;

    /**
     * 最近消息文本列表。
     */
    private List<String> recentMessages;

    /**
     * 当前会话摘要。
     */
    private String conversationSummary;

    /**
     * 长期偏好列表。
     */
    private List<String> longTermPreferences;

    /**
     * 本次是否发生摘要回退。
     */
    private boolean fallbackUsed;
}

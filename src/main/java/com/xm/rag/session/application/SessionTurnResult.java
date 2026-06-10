package com.xm.rag.session.application;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 会话轮次写入结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SessionTurnResult {

    /**
     * 当前使用的会话提供方名称。
     */
    private String provider;

    /**
     * 当前写回后的会话摘要。
     */
    private String conversationSummary;

    /**
     * 写回后的最近消息文本列表。
     */
    private List<String> recentMessages;

    /**
     * 本轮是否更新了摘要。
     */
    private boolean summaryUpdated;

    /**
     * 本轮是否触发了摘要回退。
     */
    private boolean fallbackUsed;
}

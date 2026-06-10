package com.xm.rag.session.port;

import com.xm.rag.session.application.SessionSummaryCommand;

/**
 * 会话摘要提供方接口。
 */
public interface SessionSummaryProvider {

    /**
     * 生成会话摘要。
     *
     * @param command 摘要命令
     * @return 会话摘要文本
     */
    String summarize(SessionSummaryCommand command);

    /**
     * 返回当前摘要提供方名称。
     *
     * @return 提供方名称
     */
    String providerName();
}

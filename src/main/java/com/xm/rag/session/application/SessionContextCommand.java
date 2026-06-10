package com.xm.rag.session.application;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 会话上下文装载命令。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SessionContextCommand {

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
     * 当前问题。
     */
    private String question;
}

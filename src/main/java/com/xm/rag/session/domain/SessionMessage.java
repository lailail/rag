package com.xm.rag.session.domain;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 会话消息对象。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SessionMessage {

    /**
     * 当前消息的角色类型。
     */
    private SessionMessageRole role;

    /**
     * 当前消息的文本内容。
     */
    private String content;

    /**
     * 当前消息写入会话的时间。
     */
    private Instant createdAt;
}

package com.xm.rag.answer.application;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 问答模型调用请求。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnswerProviderRequest {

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
     * 已渲染完成的 Prompt 文本。
     */
    private String prompt;

    /**
     * 本次调用使用的模型名称。
     */
    private String model;

    /**
     * 本次调用使用的 Prompt 版本号。
     */
    private String promptVersion;
}

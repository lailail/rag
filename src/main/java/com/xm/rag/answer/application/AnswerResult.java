package com.xm.rag.answer.application;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 问答结果返回对象。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnswerResult {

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
     * 最终答案正文。
     */
    private String answerText;

    /**
     * 当前结果是否属于“无答案”场景。
     */
    private boolean noAnswer;

    /**
     * 当前结果是否走了回退逻辑。
     */
    private boolean fallbackUsed;

    /**
     * 本次使用的回答提供方标识。
     */
    private String provider;

    /**
     * 本次使用的模型名称。
     */
    private String model;

    /**
     * 本次使用的答案 prompt 版本。
     */
    private String answerPromptVersion;

    /**
     * 本次使用的引用 prompt 版本。
     */
    private String citationPromptVersion;

    /**
     * 本次回答对应的引用结果集合。
     */
    private List<AnswerCitation> citations;
}

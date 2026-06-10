package com.xm.rag.query.api;

import com.xm.rag.answer.application.AnswerCitation;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统一问答接口响应体。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnswerQueryResponse {

    /**
     * 查询唯一标识。
     */
    private String queryId;

    /**
     * 追踪标识。
     */
    private String traceId;

    /**
     * 答案正文。
     */
    private String answerText;

    /**
     * 是否为无答案结果。
     */
    private boolean noAnswer;

    /**
     * 是否发生了回退。
     */
    private boolean fallbackUsed;

    /**
     * 引用结果列表。
     */
    private List<AnswerCitation> citations;

    /**
     * 全链路耗时，单位毫秒。
     */
    private long totalLatencyMs;
}

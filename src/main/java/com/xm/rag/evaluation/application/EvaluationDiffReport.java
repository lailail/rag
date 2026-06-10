package com.xm.rag.evaluation.application;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 评测 diff 报告。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EvaluationDiffReport {

    /**
     * 当前运行标识。
     */
    private String runId;

    /**
     * 对比基线运行标识。
     */
    private String comparedRunId;

    /**
     * Recall 命中率变化。
     */
    private double recallHitRateDelta;

    /**
     * 引用命中率变化。
     */
    private double citationHitRateDelta;

    /**
     * 答案要点命中率变化。
     */
    private double answerPointHitRateDelta;

    /**
     * 平均总耗时变化。
     */
    private double averageTotalLatencyMsDelta;

    /**
     * 平均问答耗时变化。
     */
    private double averageAnswerLatencyMsDelta;

    /**
     * 回退率变化。
     */
    private double fallbackRateDelta;
}

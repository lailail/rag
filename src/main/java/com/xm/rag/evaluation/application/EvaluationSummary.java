package com.xm.rag.evaluation.application;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 评测汇总结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EvaluationSummary {

    /**
     * 运行标识。
     */
    private String runId;

    /**
     * 数据集版本号。
     */
    private String datasetVersion;

    /**
     * 样本总数。
     */
    private int sampleCount;

    /**
     * Recall 文档命中率。
     */
    private double recallHitRate;

    /**
     * 引用文档命中率。
     */
    private double citationHitRate;

    /**
     * 答案要点平均命中率。
     */
    private double answerPointHitRate;

    /**
     * 无答案匹配率。
     */
    private double noAnswerAccuracy;

    /**
     * 平均全链路耗时。
     */
    private double averageTotalLatencyMs;

    /**
     * 平均问答耗时。
     */
    private double averageAnswerLatencyMs;

    /**
     * 回退率。
     */
    private double fallbackRate;
}

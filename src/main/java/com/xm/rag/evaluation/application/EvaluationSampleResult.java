package com.xm.rag.evaluation.application;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 单条评测样本执行结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EvaluationSampleResult {

    /**
     * 样本标识。
     */
    private String sampleId;

    /**
     * 查询标识。
     */
    private String queryId;

    /**
     * 追踪标识。
     */
    private String traceId;

    /**
     * 数据集版本号。
     */
    private String datasetVersion;

    /**
     * 回答正文。
     */
    private String answerText;

    /**
     * 最终是否返回无答案。
     */
    private boolean noAnswer;

    /**
     * 是否发生回退。
     */
    private boolean fallbackUsed;

    /**
     * Recall 是否命中期望文档。
     */
    private boolean recallDocumentMatched;

    /**
     * 引用是否命中期望文档。
     */
    private boolean citationDocumentMatched;

    /**
     * 引用数量是否满足期望。
     */
    private boolean citationCountMatched;

    /**
     * 无答案结果是否符合预期。
     */
    private boolean noAnswerMatched;

    /**
     * 答案要点命中率。
     */
    private double answerPointHitRate;

    /**
     * 实际返回的引用文档标识列表。
     */
    private List<String> actualDocumentIds;

    /**
     * 实际返回的文件名列表。
     */
    private List<String> actualFileNames;

    /**
     * 全链路耗时。
     */
    private long totalLatencyMs;

    /**
     * Query Rewrite 耗时。
     */
    private long rewriteLatencyMs;

    /**
     * 混合召回耗时。
     */
    private long recallLatencyMs;

    /**
     * rerank 耗时。
     */
    private long rerankLatencyMs;

    /**
     * 压缩耗时。
     */
    private long compressionLatencyMs;

    /**
     * 问答耗时。
     */
    private long answerLatencyMs;
}

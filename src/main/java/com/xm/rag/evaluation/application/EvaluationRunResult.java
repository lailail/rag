package com.xm.rag.evaluation.application;

import java.nio.file.Path;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 评测执行结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EvaluationRunResult {

    /**
     * 运行标识。
     */
    private String runId;

    /**
     * 样本明细结果。
     */
    private List<EvaluationSampleResult> sampleResults;

    /**
     * 汇总结果。
     */
    private EvaluationSummary summary;

    /**
     * diff 结果。
     */
    private EvaluationDiffReport diffReport;

    /**
     * 样本明细文件路径。
     */
    private Path samplesFile;

    /**
     * 汇总文件路径。
     */
    private Path summaryFile;

    /**
     * diff 文件路径。
     */
    private Path diffFile;
}

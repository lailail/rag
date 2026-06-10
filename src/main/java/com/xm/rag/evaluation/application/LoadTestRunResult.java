package com.xm.rag.evaluation.application;

import java.nio.file.Path;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 压测执行结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoadTestRunResult {

    /**
     * 运行标识。
     */
    private String runId;

    /**
     * 请求明细。
     */
    private List<LoadTestSampleResult> sampleResults;

    /**
     * 分档汇总。
     */
    private List<LoadTestLevelSummary> levelSummaries;

    /**
     * 输出文件路径。
     */
    private Path outputFile;
}

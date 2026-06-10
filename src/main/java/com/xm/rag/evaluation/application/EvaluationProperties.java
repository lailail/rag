package com.xm.rag.evaluation.application;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 离线评测配置。
 */
@Data
@ConfigurationProperties(prefix = "rag.eval")
public class EvaluationProperties {

    /**
     * 是否启用离线评测 runner。
     */
    private boolean enabled = false;

    /**
     * baseline 数据集路径。
     */
    private String datasetPath = "data/eval/phase6-baseline/baseline-v1.json";

    /**
     * 评测结果输出目录。
     */
    private String outputDir = "outputs/eval";

    /**
     * 数据集版本号。
     */
    private String datasetVersion = "phase6-baseline-v1";
}

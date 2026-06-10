package com.xm.rag.evaluation.application;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 压测配置。
 */
@Data
@ConfigurationProperties(prefix = "rag.load-test")
public class LoadTestProperties {

    /**
     * 是否启用压测 runner。
     */
    private boolean enabled = false;

    /**
     * 统一问答接口地址。
     */
    private String endpointUrl = "http://localhost:8080/api/v1/query/answer";

    /**
     * 压测样本数据集路径。
     */
    private String datasetPath = "data/eval/phase6-baseline/baseline-v1.json";

    /**
     * 压测结果输出目录。
     */
    private String outputDir = "outputs/load-test";

    /**
     * 并发档位列表，逗号分隔。
     */
    private String concurrencyLevels = "5,20";

    /**
     * 每个并发档位的请求数。
     */
    private int requestsPerLevel = 10;

    /**
     * 单次请求超时时间，单位秒。
     */
    private int requestTimeoutSeconds = 60;
}

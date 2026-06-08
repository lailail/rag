package com.xm.rag.ingestion.application;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 文档解析链路配置。
 */
@Data
@ConfigurationProperties(prefix = "rag.parse")
public class DocumentParseProperties {

    /**
     * 是否启用解析链路。
     */
    private boolean enabled = true;

    /**
     * 解析消费者组。
     */
    private String consumerGroup = "rag-parse-worker";

    /**
     * 最大写出字符数。
     */
    private int maxContentCharacters = 1_000_000;

    /**
     * 是否启用 OCR。
     */
    private boolean ocrEnabled = true;

    /**
     * OCR 失败后是否回退到纯文本解析。
     */
    private boolean fallbackToTextParseOnOcrFailure = true;

    /**
     * Tesseract 可执行文件所在目录，可为空。
     */
    private String tesseractPath;

    /**
     * OCR 语言配置。
     */
    private String tesseractLanguage = "eng+chi_sim";

    /**
     * PDF OCR 策略。
     */
    private String pdfOcrStrategy = "ocr_and_text";

    /**
     * 解析失败后允许的最大尝试次数，达到后进入死信状态。
     */
    private int maxRetryCount = 3;

    /**
     * 解析失败后下次重试的退避秒数。
     */
    private long retryBackoffSeconds = 300;

    /**
     * 是否启用解析失败任务的自动重试调度。
     */
    private boolean retrySchedulerEnabled = true;

    /**
     * 解析失败任务重试调度的批量大小。
     */
    private int retryBatchSize = 100;

    /**
     * 解析失败任务重试调度的执行间隔秒数。
     */
    private long retrySchedulerFixedDelaySeconds = 60;
}

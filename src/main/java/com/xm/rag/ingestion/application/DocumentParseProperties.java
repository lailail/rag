package com.xm.rag.ingestion.application;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 文档解析链路配置。
 */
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

    public boolean enabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String consumerGroup() {
        return consumerGroup;
    }

    public void setConsumerGroup(String consumerGroup) {
        this.consumerGroup = consumerGroup;
    }

    public int maxContentCharacters() {
        return maxContentCharacters;
    }

    public void setMaxContentCharacters(int maxContentCharacters) {
        this.maxContentCharacters = maxContentCharacters;
    }

    public boolean ocrEnabled() {
        return ocrEnabled;
    }

    public void setOcrEnabled(boolean ocrEnabled) {
        this.ocrEnabled = ocrEnabled;
    }

    public boolean fallbackToTextParseOnOcrFailure() {
        return fallbackToTextParseOnOcrFailure;
    }

    public void setFallbackToTextParseOnOcrFailure(boolean fallbackToTextParseOnOcrFailure) {
        this.fallbackToTextParseOnOcrFailure = fallbackToTextParseOnOcrFailure;
    }

    public String tesseractPath() {
        return tesseractPath;
    }

    public void setTesseractPath(String tesseractPath) {
        this.tesseractPath = tesseractPath;
    }

    public String tesseractLanguage() {
        return tesseractLanguage;
    }

    public void setTesseractLanguage(String tesseractLanguage) {
        this.tesseractLanguage = tesseractLanguage;
    }

    public String pdfOcrStrategy() {
        return pdfOcrStrategy;
    }

    public void setPdfOcrStrategy(String pdfOcrStrategy) {
        this.pdfOcrStrategy = pdfOcrStrategy;
    }
}

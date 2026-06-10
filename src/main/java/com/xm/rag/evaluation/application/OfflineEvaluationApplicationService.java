package com.xm.rag.evaluation.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xm.rag.observability.TraceIdHolder;
import com.xm.rag.query.application.RagQueryApplicationService;
import com.xm.rag.query.application.RagQueryCommand;
import com.xm.rag.query.application.RagQueryResult;
import com.xm.rag.retrieval.domain.RetrievalFilter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 离线评测应用服务。
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "rag.eval", name = "enabled", havingValue = "true")
public class OfflineEvaluationApplicationService {

    /**
     * 时间格式化器。
     */
    private static final DateTimeFormatter RUN_ID_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    /**
     * 查询编排服务。
     */
    private final RagQueryApplicationService ragQueryApplicationService;

    /**
     * 样本加载器。
     */
    private final EvaluationSampleLoader evaluationSampleLoader;

    /**
     * JSON 工具。
     */
    private final ObjectMapper objectMapper;

    /**
     * 评测配置。
     */
    private final EvaluationProperties properties;

    /**
     * 构造离线评测服务。
     *
     * @param ragQueryApplicationService 查询编排服务
     * @param evaluationSampleLoader 样本加载器
     * @param objectMapper JSON 工具
     * @param properties 评测配置
     */
    public OfflineEvaluationApplicationService(RagQueryApplicationService ragQueryApplicationService,
                                               EvaluationSampleLoader evaluationSampleLoader,
                                               ObjectMapper objectMapper,
                                               EvaluationProperties properties) {
        this.ragQueryApplicationService = ragQueryApplicationService;
        this.evaluationSampleLoader = evaluationSampleLoader;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    /**
     * 执行一次完整离线评测。
     *
     * @return 评测执行结果
     * @throws IOException 文件读写异常
     */
    public EvaluationRunResult runEvaluation() throws IOException {
        Path datasetPath = Path.of(properties.getDatasetPath());
        List<EvaluationSample> samples = evaluationSampleLoader.loadSamples(datasetPath);
        String runId = "eval-" + LocalDateTime.now().format(RUN_ID_FORMATTER);
        Path runDir = Path.of(properties.getOutputDir(), runId);
        Files.createDirectories(runDir);

        log.info("开始执行离线评测 runId={} datasetPath={} datasetVersion={} sampleCount={}",
            runId,
            datasetPath,
            properties.getDatasetVersion(),
            samples.size()
        );

        List<EvaluationSampleResult> sampleResults = new ArrayList<>();
        for (EvaluationSample sample : samples) {
            String traceId = "eval-" + sample.getSampleId();
            TraceIdHolder.setTraceId(traceId);
            try {
                log.info("开始执行评测样本 runId={} sampleId={} tenantId={} kbId={} sessionId={}",
                    runId,
                    sample.getSampleId(),
                    sample.getTenantId(),
                    sample.getKbId(),
                    sample.getSessionId()
                );
                RagQueryResult queryResult = ragQueryApplicationService.query(new RagQueryCommand(
                    sample.getSampleId() + "-query",
                    sample.getTenantId(),
                    sample.getKbId(),
                    sample.getSessionId(),
                    sample.getQuestion(),
                    new RetrievalFilter(
                        sample.getTenantId(),
                        sample.getKbId(),
                        sample.getRequestDocumentIds(),
                        sample.getRequestFileNames(),
                        sample.getRequestSectionPaths()
                    )
                ), traceId);
                sampleResults.add(toSampleResult(sample, queryResult));
                log.info("评测样本执行完成 runId={} sampleId={} traceId={} totalLatencyMs={} noAnswer={} fallbackUsed={}",
                    runId,
                    sample.getSampleId(),
                    traceId,
                    queryResult.getTotalLatencyMs(),
                    queryResult.getAnswerResult().isNoAnswer(),
                    queryResult.getAnswerResult().isFallbackUsed()
                );
            } catch (Exception exception) {
                log.error("评测样本执行失败 runId={} sampleId={} traceId={} reason={}",
                    runId,
                    sample.getSampleId(),
                    traceId,
                    exception.getMessage(),
                    exception
                );
                throw exception;
            } finally {
                TraceIdHolder.clear();
            }
        }

        EvaluationSummary summary = buildSummary(runId, sampleResults);
        EvaluationDiffReport diffReport = buildDiff(runId, runDir, summary);

        Path samplesFile = runDir.resolve("samples.json");
        Path summaryFile = runDir.resolve("summary.json");
        Path diffFile = runDir.resolve("diff.json");
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(samplesFile.toFile(), sampleResults);
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(summaryFile.toFile(), summary);
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(diffFile.toFile(), diffReport);

        log.info("离线评测执行完成 runId={} datasetVersion={} sampleCount={} outputDir={}",
            runId,
            properties.getDatasetVersion(),
            sampleResults.size(),
            runDir
        );
        return new EvaluationRunResult(runId, sampleResults, summary, diffReport, samplesFile, summaryFile, diffFile);
    }

    /**
     * 将查询结果转换为样本结果。
     *
     * @param sample 原始样本
     * @param queryResult 查询结果
     * @return 样本结果
     */
    private EvaluationSampleResult toSampleResult(EvaluationSample sample, RagQueryResult queryResult) {
        List<com.xm.rag.answer.application.AnswerCitation> citations = queryResult.getAnswerResult().getCitations() == null
            ? List.of()
            : queryResult.getAnswerResult().getCitations();
        List<String> actualRecalledDocumentIds = queryResult.getCompressionResult().getDocuments() == null
            ? List.of()
            : queryResult.getCompressionResult().getDocuments().stream()
                .map(document -> document.getDocumentId())
                .filter(value -> value != null && !value.isBlank())
                .distinct()
                .toList();
        List<String> actualDocumentIds = citations.stream()
            .map(citation -> citation.getDocumentId())
            .filter(value -> value != null && !value.isBlank())
            .distinct()
            .toList();
        List<String> actualFileNames = citations.stream()
            .map(citation -> citation.getFileName())
            .filter(value -> value != null && !value.isBlank())
            .distinct()
            .toList();

        boolean recallDocumentMatched = containsAny(actualRecalledDocumentIds, defaultList(sample.getExpectedDocumentIds()));
        boolean citationDocumentMatched = containsAny(actualDocumentIds, defaultList(sample.getExpectedDocumentIds()));
        boolean citationCountMatched = citations.size()
            >= (sample.getExpectedCitationCount() == null ? 0 : sample.getExpectedCitationCount());
        boolean noAnswerMatched = sample.isExpectNoAnswer() == queryResult.getAnswerResult().isNoAnswer();

        return new EvaluationSampleResult(
            sample.getSampleId(),
            queryResult.getQueryId(),
            queryResult.getTraceId(),
            sample.getDatasetVersion(),
            queryResult.getAnswerResult().getAnswerText(),
            queryResult.getAnswerResult().isNoAnswer(),
            queryResult.getAnswerResult().isFallbackUsed(),
            recallDocumentMatched,
            citationDocumentMatched,
            citationCountMatched,
            noAnswerMatched,
            computeAnswerPointHitRate(sample.getExpectedAnswerPoints(), queryResult.getAnswerResult().getAnswerText()),
            actualDocumentIds,
            actualFileNames,
            queryResult.getTotalLatencyMs(),
            queryResult.getRewriteLatencyMs(),
            queryResult.getRecallLatencyMs(),
            queryResult.getRerankLatencyMs(),
            queryResult.getCompressionLatencyMs(),
            queryResult.getAnswerLatencyMs()
        );
    }

    /**
     * 计算汇总结果。
     *
     * @param runId 运行标识
     * @param sampleResults 样本结果列表
     * @return 汇总结果
     */
    private EvaluationSummary buildSummary(String runId, List<EvaluationSampleResult> sampleResults) {
        int count = sampleResults.size();
        return new EvaluationSummary(
            runId,
            properties.getDatasetVersion(),
            count,
            ratio(sampleResults.stream().filter(EvaluationSampleResult::isRecallDocumentMatched).count(), count),
            ratio(sampleResults.stream().filter(EvaluationSampleResult::isCitationDocumentMatched).count(), count),
            average(sampleResults.stream().map(EvaluationSampleResult::getAnswerPointHitRate).toList()),
            ratio(sampleResults.stream().filter(EvaluationSampleResult::isNoAnswerMatched).count(), count),
            averageLong(sampleResults.stream().map(EvaluationSampleResult::getTotalLatencyMs).toList()),
            averageLong(sampleResults.stream().map(EvaluationSampleResult::getAnswerLatencyMs).toList()),
            ratio(sampleResults.stream().filter(EvaluationSampleResult::isFallbackUsed).count(), count)
        );
    }

    /**
     * 构造与上一次运行结果的 diff 报告。
     *
     * @param runId 当前运行标识
     * @param currentRunDir 当前运行目录
     * @param currentSummary 当前汇总结果
     * @return diff 报告
     * @throws IOException 文件读取异常
     */
    private EvaluationDiffReport buildDiff(String runId, Path currentRunDir, EvaluationSummary currentSummary) throws IOException {
        Path outputDir = Path.of(properties.getOutputDir());
        if (!Files.exists(outputDir)) {
            return new EvaluationDiffReport(runId, "", 0D, 0D, 0D, 0D, 0D, 0D);
        }

        List<Path> previousSummaryFiles;
        try (Stream<Path> directoryStream = Files.list(outputDir)) {
            previousSummaryFiles = directoryStream
                .filter(Files::isDirectory)
                .filter(path -> !path.equals(currentRunDir))
                .map(path -> path.resolve("summary.json"))
                .filter(Files::exists)
                .sorted(Comparator.comparing(path -> path.toFile().lastModified(), Comparator.reverseOrder()))
                .toList();
        }
        if (previousSummaryFiles.isEmpty()) {
            return new EvaluationDiffReport(runId, "", 0D, 0D, 0D, 0D, 0D, 0D);
        }

        EvaluationSummary previousSummary = objectMapper.readValue(previousSummaryFiles.get(0).toFile(), EvaluationSummary.class);
        return new EvaluationDiffReport(
            runId,
            previousSummary.getRunId(),
            currentSummary.getRecallHitRate() - previousSummary.getRecallHitRate(),
            currentSummary.getCitationHitRate() - previousSummary.getCitationHitRate(),
            currentSummary.getAnswerPointHitRate() - previousSummary.getAnswerPointHitRate(),
            currentSummary.getAverageTotalLatencyMs() - previousSummary.getAverageTotalLatencyMs(),
            currentSummary.getAverageAnswerLatencyMs() - previousSummary.getAverageAnswerLatencyMs(),
            currentSummary.getFallbackRate() - previousSummary.getFallbackRate()
        );
    }

    /**
     * 计算答案要点命中率。
     *
     * @param expectedAnswerPoints 期望要点列表
     * @param answerText 实际答案
     * @return 命中率
     */
    private double computeAnswerPointHitRate(List<String> expectedAnswerPoints, String answerText) {
        List<String> expected = defaultList(expectedAnswerPoints);
        if (expected.isEmpty()) {
            return 1D;
        }
        String normalizedAnswer = answerText == null ? "" : answerText.toLowerCase(Locale.ROOT);
        long matchedCount = expected.stream()
            .map(value -> value == null ? "" : value.toLowerCase(Locale.ROOT))
            .filter(value -> !value.isBlank())
            .filter(normalizedAnswer::contains)
            .count();
        return ratio(matchedCount, expected.size());
    }

    /**
     * 判断实际结果是否包含任一预期值。
     *
     * @param actualValues 实际值列表
     * @param expectedValues 预期值列表
     * @return 是否命中
     */
    private boolean containsAny(List<String> actualValues, List<String> expectedValues) {
        if (expectedValues.isEmpty()) {
            return true;
        }
        return actualValues.stream().anyMatch(expectedValues::contains);
    }

    /**
     * 计算比例。
     *
     * @param numerator 分子
     * @param denominator 分母
     * @return 比例
     */
    private double ratio(long numerator, int denominator) {
        if (denominator <= 0) {
            return 0D;
        }
        return (double) numerator / (double) denominator;
    }

    /**
     * 计算浮点平均值。
     *
     * @param values 值列表
     * @return 平均值
     */
    private double average(List<Double> values) {
        if (values == null || values.isEmpty()) {
            return 0D;
        }
        return values.stream().mapToDouble(Double::doubleValue).average().orElse(0D);
    }

    /**
     * 计算长整型平均值。
     *
     * @param values 值列表
     * @return 平均值
     */
    private double averageLong(List<Long> values) {
        if (values == null || values.isEmpty()) {
            return 0D;
        }
        return values.stream().mapToLong(Long::longValue).average().orElse(0D);
    }

    /**
     * 返回非空字符串列表。
     *
     * @param values 原始值列表
     * @return 非空字符串列表
     */
    private List<String> defaultList(List<String> values) {
        if (values == null) {
            return List.of();
        }
        return values.stream()
            .filter(value -> value != null && !value.isBlank())
            .collect(Collectors.toList());
    }
}

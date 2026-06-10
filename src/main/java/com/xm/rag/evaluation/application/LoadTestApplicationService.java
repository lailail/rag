package com.xm.rag.evaluation.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * 压测应用服务。
 */
@Slf4j
@Service
@ConditionalOnProperty(prefix = "rag.load-test", name = "enabled", havingValue = "true")
public class LoadTestApplicationService {

    /**
     * 时间格式化器。
     */
    private static final DateTimeFormatter RUN_ID_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    /**
     * 样本加载器。
     */
    private final EvaluationSampleLoader evaluationSampleLoader;

    /**
     * JSON 工具。
     */
    private final ObjectMapper objectMapper;

    /**
     * 压测配置。
     */
    private final LoadTestProperties properties;

    /**
     * 构造压测服务。
     *
     * @param evaluationSampleLoader 样本加载器
     * @param objectMapper JSON 工具
     * @param properties 压测配置
     */
    public LoadTestApplicationService(EvaluationSampleLoader evaluationSampleLoader,
                                      ObjectMapper objectMapper,
                                      LoadTestProperties properties) {
        this.evaluationSampleLoader = evaluationSampleLoader;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    /**
     * 执行压测并输出结果文件。
     *
     * @return 压测执行结果
     * @throws Exception 执行异常
     */
    public LoadTestRunResult runLoadTest() throws Exception {
        List<EvaluationSample> samples = evaluationSampleLoader.loadSamples(Path.of(properties.getDatasetPath()));
        if (samples.isEmpty()) {
            throw new IllegalStateException("压测样本不能为空，无法执行 Phase 6 压测任务");
        }
        List<Integer> levels = parseLevels(properties.getConcurrencyLevels());
        String runId = "loadtest-" + LocalDateTime.now().format(RUN_ID_FORMATTER);
        Path runDir = Path.of(properties.getOutputDir(), runId);
        Files.createDirectories(runDir);

        log.info("开始执行压测 runId={} endpointUrl={} datasetPath={} levels={} requestsPerLevel={}",
            runId,
            properties.getEndpointUrl(),
            properties.getDatasetPath(),
            levels,
            properties.getRequestsPerLevel()
        );

        HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(properties.getRequestTimeoutSeconds()))
            .build();

        List<LoadTestSampleResult> sampleResults = new ArrayList<>();
        List<LoadTestLevelSummary> levelSummaries = new ArrayList<>();
        for (int level : levels) {
            log.info("开始执行压测档位 runId={} concurrencyLevel={}", runId, level);
            List<LoadTestSampleResult> levelResults = runLevel(httpClient, samples, level);
            sampleResults.addAll(levelResults);
            LoadTestLevelSummary levelSummary = buildLevelSummary(level, levelResults);
            levelSummaries.add(levelSummary);
            log.info("压测档位执行完成 runId={} concurrencyLevel={} successRate={} p95LatencyMs={} averageLatencyMs={}",
                runId,
                level,
                levelSummary.getSuccessRate(),
                levelSummary.getP95LatencyMs(),
                levelSummary.getAverageLatencyMs()
            );
        }

        Path outputFile = runDir.resolve("load-test-summary.json");
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(outputFile.toFile(), levelSummaries);
        log.info("压测执行完成 runId={} endpointUrl={} outputFile={}",
            runId,
            properties.getEndpointUrl(),
            outputFile
        );
        return new LoadTestRunResult(runId, sampleResults, levelSummaries, outputFile);
    }

    /**
     * 执行单个并发档位的压测。
     *
     * @param httpClient HTTP 客户端
     * @param samples 样本列表
     * @param level 并发档位
     * @return 明细结果
     * @throws Exception 执行异常
     */
    private List<LoadTestSampleResult> runLevel(HttpClient httpClient,
                                                List<EvaluationSample> samples,
                                                int level) throws Exception {
        ExecutorService executorService = Executors.newFixedThreadPool(level);
        try {
            List<Future<LoadTestSampleResult>> futures = new ArrayList<>();
            for (int index = 0; index < properties.getRequestsPerLevel(); index++) {
                final int requestIndex = index;
                final EvaluationSample sample = samples.get(index % samples.size());
                futures.add(executorService.submit(() -> executeSingleRequest(httpClient, sample, level, requestIndex)));
            }

            List<LoadTestSampleResult> results = new ArrayList<>();
            for (Future<LoadTestSampleResult> future : futures) {
                results.add(future.get());
            }
            return results;
        } finally {
            executorService.shutdownNow();
        }
    }

    /**
     * 执行单次压测请求。
     *
     * @param httpClient HTTP 客户端
     * @param sample 样本
     * @param level 并发档位
     * @param requestIndex 请求序号
     * @return 请求结果
     */
    private LoadTestSampleResult executeSingleRequest(HttpClient httpClient,
                                                      EvaluationSample sample,
                                                      int level,
                                                      int requestIndex) {
        String traceId = "load-" + UUID.randomUUID();
        long start = System.nanoTime();
        try {
            String payload = objectMapper.writeValueAsString(java.util.Map.of(
                "queryId", sample.getSampleId() + "-load-" + requestIndex,
                "tenantId", sample.getTenantId(),
                "kbId", sample.getKbId(),
                "sessionId", sample.getSessionId(),
                "question", sample.getQuestion(),
                "documentIds", sample.getRequestDocumentIds(),
                "fileNames", sample.getRequestFileNames(),
                "sectionPaths", sample.getRequestSectionPaths()
            ));
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(properties.getEndpointUrl()))
                .timeout(Duration.ofSeconds(properties.getRequestTimeoutSeconds()))
                .header("Content-Type", "application/json")
                .header("X-Trace-Id", traceId)
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            long latencyMs = Math.max(0L, (System.nanoTime() - start) / 1_000_000L);
            boolean success = response.statusCode() >= 200 && response.statusCode() < 300;
            if (success) {
                JsonNode responseNode = objectMapper.readTree(response.body());
                if (responseNode.has("traceId") && !responseNode.get("traceId").isNull()) {
                    traceId = responseNode.get("traceId").asText(traceId);
                }
            }
            return new LoadTestSampleResult(level, requestIndex, success, response.statusCode(), latencyMs, traceId);
        } catch (Exception exception) {
            long latencyMs = Math.max(0L, (System.nanoTime() - start) / 1_000_000L);
            log.error("压测请求执行失败 concurrencyLevel={} requestIndex={} traceId={} sampleId={} reason={}",
                level,
                requestIndex,
                traceId,
                sample.getSampleId(),
                exception.getMessage(),
                exception
            );
            return new LoadTestSampleResult(level, requestIndex, false, 500, latencyMs, traceId);
        }
    }

    /**
     * 构建单个并发档位的汇总结果。
     *
     * @param level 并发档位
     * @param levelResults 明细结果
     * @return 汇总结果
     */
    private LoadTestLevelSummary buildLevelSummary(int level, List<LoadTestSampleResult> levelResults) {
        List<Long> latencies = levelResults.stream()
            .map(LoadTestSampleResult::getLatencyMs)
            .sorted()
            .toList();
        return new LoadTestLevelSummary(
            level,
            levelResults.size(),
            levelResults.isEmpty() ? 0D : (double) levelResults.stream().filter(LoadTestSampleResult::isSuccess).count() / levelResults.size(),
            percentile(latencies, 0.50D),
            percentile(latencies, 0.90D),
            percentile(latencies, 0.95D),
            percentile(latencies, 0.99D),
            latencies.stream().mapToLong(Long::longValue).average().orElse(0D)
        );
    }

    /**
     * 解析并发档位配置。
     *
     * @param levelsText 并发档位文本
     * @return 并发档位列表
     */
    private List<Integer> parseLevels(String levelsText) {
        if (levelsText == null || levelsText.isBlank()) {
            return List.of(5, 20);
        }
        List<Integer> levels = new ArrayList<>();
        for (String value : levelsText.split(",")) {
            String trimmed = value.trim();
            if (!trimmed.isEmpty()) {
                int level = Integer.parseInt(trimmed);
                if (level <= 0) {
                    throw new IllegalArgumentException("压测并发档位必须为正整数: " + trimmed);
                }
                levels.add(level);
            }
        }
        return levels;
    }

    /**
     * 计算分位值。
     *
     * @param values 有序值列表
     * @param rate 分位比例
     * @return 分位值
     */
    private long percentile(List<Long> values, double rate) {
        if (values == null || values.isEmpty()) {
            return 0L;
        }
        int index = (int) Math.ceil(rate * values.size()) - 1;
        index = Math.max(0, Math.min(index, values.size() - 1));
        return values.get(index);
    }
}

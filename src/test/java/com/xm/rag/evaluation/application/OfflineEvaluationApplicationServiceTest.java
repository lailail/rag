package com.xm.rag.evaluation.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xm.rag.answer.application.AnswerCitation;
import com.xm.rag.answer.application.AnswerResult;
import com.xm.rag.query.application.RagQueryApplicationService;
import com.xm.rag.query.application.RagQueryResult;
import com.xm.rag.retrieval.application.CompressedDocumentContext;
import com.xm.rag.retrieval.application.CompressionResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 离线评测应用服务测试。
 */
@ExtendWith(MockitoExtension.class)
class OfflineEvaluationApplicationServiceTest {

    /**
     * 查询编排服务。
     */
    @Mock
    private RagQueryApplicationService ragQueryApplicationService;

    /**
     * 验证离线评测会输出样本明细、汇总和 diff 文件。
     *
     * @param tempDir 临时目录
     * @throws Exception 测试异常
     */
    @Test
    void shouldGenerateEvaluationArtifacts(@TempDir Path tempDir) throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        EvaluationSampleLoader loader = new EvaluationSampleLoader(objectMapper);
        EvaluationProperties properties = new EvaluationProperties();

        Path datasetFile = tempDir.resolve("baseline-v1.json");
        Path outputDir = tempDir.resolve("outputs");
        Files.createDirectories(outputDir.resolve("eval-previous"));
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(
            outputDir.resolve("eval-previous").resolve("summary.json").toFile(),
            new EvaluationSummary("eval-previous", "phase6-baseline-v1", 1, 0.50D, 0.50D, 0.50D, 1D, 200D, 100D, 0D)
        );

        List<EvaluationSample> samples = List.of(
            new EvaluationSample(
                "sample-1",
                "tenant-a",
                "kb-a",
                "session-a",
                "制度A的审批人是谁",
                List.of("doc-1"),
                List.of("制度A.pdf"),
                List.of("第一章"),
                List.of("平台主管"),
                1,
                false,
                List.of("doc-1"),
                List.of("制度A.pdf"),
                List.of("第一章"),
                List.of("single-doc"),
                "phase6-baseline-v1"
            )
        );
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(datasetFile.toFile(), samples);

        properties.setDatasetPath(datasetFile.toString());
        properties.setOutputDir(outputDir.toString());
        properties.setDatasetVersion("phase6-baseline-v1");

        when(ragQueryApplicationService.query(any(), any())).thenReturn(buildQueryResult());

        OfflineEvaluationApplicationService service = new OfflineEvaluationApplicationService(
            ragQueryApplicationService,
            loader,
            objectMapper,
            properties
        );

        EvaluationRunResult runResult = service.runEvaluation();

        assertThat(runResult.getSamplesFile()).exists();
        assertThat(runResult.getSummaryFile()).exists();
        assertThat(runResult.getDiffFile()).exists();
        assertThat(runResult.getSampleResults()).hasSize(1);
        assertThat(runResult.getSummary().getRecallHitRate()).isEqualTo(1D);
        assertThat(runResult.getSummary().getCitationHitRate()).isEqualTo(1D);
        assertThat(runResult.getDiffReport().getComparedRunId()).isEqualTo("eval-previous");
        assertThat(runResult.getDiffReport().getRecallHitRateDelta()).isEqualTo(0.50D);

        List<EvaluationSampleResult> storedSampleResults = objectMapper.readValue(
            runResult.getSamplesFile().toFile(),
            new TypeReference<List<EvaluationSampleResult>>() {
            }
        );
        assertThat(storedSampleResults).hasSize(1);
        assertThat(storedSampleResults.get(0).getActualDocumentIds()).containsExactly("doc-1");
    }

    /**
     * 构造评测时使用的查询结果。
     *
     * @return 查询结果
     */
    private RagQueryResult buildQueryResult() {
        return new RagQueryResult(
            "query-1",
            "trace-sample-1",
            null,
            null,
            null,
            null,
            new CompressionResult(
                List.of(new CompressedDocumentContext(
                    "doc-1",
                    "tenant-a",
                    "kb-a",
                    List.of("chunk-1"),
                    List.of("第一章"),
                    "制度A.pdf",
                    List.of("vector"),
                    "制度A由平台主管审批。",
                    96,
                    0.99D
                )),
                96,
                false
            ),
            new AnswerResult(
                "query-1",
                "tenant-a",
                "kb-a",
                "session-a",
                "制度A由平台主管审批。",
                false,
                false,
                "deepseek",
                "deepseek-chat",
                "answer-v1",
                "citation-v1",
                List.of(new AnswerCitation("doc-1", "制度A.pdf", List.of("chunk-1"), List.of("第一章"), "制度A由平台主管审批。"))
            ),
            null,
            5L,
            8L,
            10L,
            15L,
            12L,
            20L,
            3L,
            73L
        );
    }
}

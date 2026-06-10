package com.xm.rag.evaluation.application;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 评测样本对象。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EvaluationSample {

    /**
     * 样本标识。
     */
    private String sampleId;

    /**
     * 租户标识。
     */
    private String tenantId;

    /**
     * 知识库标识。
     */
    private String kbId;

    /**
     * 会话标识。
     */
    private String sessionId;

    /**
     * 用户问题。
     */
    private String question;

    /**
     * 期望命中的文档标识列表。
     */
    private List<String> expectedDocumentIds;

    /**
     * 期望命中的文件名列表。
     */
    private List<String> expectedFileNames;

    /**
     * 期望命中的章节路径列表。
     */
    private List<String> expectedSectionPaths;

    /**
     * 期望答案要点列表。
     */
    private List<String> expectedAnswerPoints;

    /**
     * 期望引用数量。
     */
    private Integer expectedCitationCount;

    /**
     * 是否期望返回无答案。
     */
    private boolean expectNoAnswer;

    /**
     * 请求阶段显式限定的文档标识列表。
     */
    private List<String> requestDocumentIds;

    /**
     * 请求阶段显式限定的文件名列表。
     */
    private List<String> requestFileNames;

    /**
     * 请求阶段显式限定的章节路径列表。
     */
    private List<String> requestSectionPaths;

    /**
     * 样本标签列表。
     */
    private List<String> tags;

    /**
     * 数据集版本号。
     */
    private String datasetVersion;
}

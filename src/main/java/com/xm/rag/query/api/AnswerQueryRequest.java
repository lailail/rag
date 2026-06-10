package com.xm.rag.query.api;

import jakarta.validation.constraints.NotBlank;
import java.util.List;
import lombok.Data;

/**
 * 统一问答接口请求体。
 */
@Data
public class AnswerQueryRequest {

    /**
     * 查询唯一标识。
     */
    @NotBlank
    private String queryId;

    /**
     * 租户标识。
     */
    @NotBlank
    private String tenantId;

    /**
     * 知识库标识。
     */
    @NotBlank
    private String kbId;

    /**
     * 会话标识。
     */
    @NotBlank
    private String sessionId;

    /**
     * 用户问题。
     */
    @NotBlank
    private String question;

    /**
     * 显式限定的文档标识列表。
     */
    private List<String> documentIds;

    /**
     * 显式限定的文件名列表。
     */
    private List<String> fileNames;

    /**
     * 显式限定的章节路径列表。
     */
    private List<String> sectionPaths;
}

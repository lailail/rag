package com.xm.rag.retrieval.domain;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 检索过滤条件对象。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RetrievalFilter {

    /**
     * 租户标识。
     */
    private String tenantId;

    /**
     * 知识库标识。
     */
    private String kbId;

    /**
     * 限定的文档标识列表。
     */
    private List<String> documentIds;

    /**
     * 限定的文件名列表。
     */
    private List<String> fileNames;

    /**
     * 限定的结构路径列表。
     */
    private List<String> sectionPaths;
}

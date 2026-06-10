package com.xm.rag.answer.application;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 问答引用载荷对象。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnswerCitation {

    /**
     * 引用来源文档标识。
     */
    private String documentId;

    /**
     * 引用来源文件名。
     */
    private String fileName;

    /**
     * 命中的原始块标识列表。
     */
    private List<String> chunkIds;

    /**
     * 命中的章节路径列表。
     */
    private List<String> sectionPaths;

    /**
     * 用于展示的引用片段摘要。
     */
    private String snippet;
}

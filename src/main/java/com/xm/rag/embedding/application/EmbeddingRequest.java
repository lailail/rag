package com.xm.rag.embedding.application;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 向量化请求对象。
 */
@Data
@AllArgsConstructor
public class EmbeddingRequest {

    /**
     * 本次请求的文本列表。
     */
    private List<String> texts;

    /**
     * 模型名称。
     */
    private String model;

    /**
     * 向量维度。
     */
    private int dimensions;
}

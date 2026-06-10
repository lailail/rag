package com.xm.rag.answer.application;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 问答模型调用结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnswerProviderResult {

    /**
     * 模型返回的答案正文。
     */
    private String answerText;

    /**
     * 实际执行的提供方名称。
     */
    private String provider;

    /**
     * 实际执行的模型名称。
     */
    private String model;
}

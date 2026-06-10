package com.xm.rag.answer.port;

import com.xm.rag.answer.application.AnswerProviderRequest;
import com.xm.rag.answer.application.AnswerProviderResult;

/**
 * 问答模型提供方接口。
 */
public interface AnswerProvider {

    /**
     * 调用模型生成答案。
     *
     * @param request 模型调用请求
     * @return 模型调用结果
     */
    AnswerProviderResult generate(AnswerProviderRequest request);

    /**
     * 返回当前问答模型提供方名称。
     *
     * @return 提供方名称
     */
    String providerName();
}

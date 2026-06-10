package com.xm.rag.answer.port;

import com.xm.rag.answer.application.AnswerPromptCommand;

/**
 * Prompt 模板提供方接口。
 */
public interface PromptTemplateProvider {

    /**
     * 渲染问答 Prompt。
     *
     * @param command Prompt 渲染命令
     * @return 渲染后的 Prompt 文本
     */
    String renderAnswerPrompt(AnswerPromptCommand command);

    /**
     * 返回当前 Prompt 提供方名称。
     *
     * @return 提供方名称
     */
    String providerName();
}

package com.xm.rag.answer.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.xm.rag.answer.port.AnswerProvider;
import com.xm.rag.answer.port.PromptTemplateProvider;
import com.xm.rag.retrieval.application.CompressedDocumentContext;
import com.xm.rag.session.application.SessionContextApplicationService;
import com.xm.rag.session.application.SessionContextCommand;
import com.xm.rag.session.application.SessionContextResult;
import com.xm.rag.session.application.SessionMemoryProperties;
import com.xm.rag.session.application.SessionTurnCommand;
import com.xm.rag.session.infrastructure.AgentScopeSessionMemoryProvider;
import com.xm.rag.session.infrastructure.RuleBasedSessionSummaryProvider;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Phase 5 多轮问答流测试。
 */
class Phase5ConversationFlowTest {

    /**
     * 验证同一会话下的最近消息与摘要能够被后续问答复用。
     */
    @Test
    void shouldReuseRecentMessagesAndSummaryAcrossConversationTurns() {
        SessionMemoryProperties sessionProperties = new SessionMemoryProperties();
        sessionProperties.setRecentMessageLimit(4);
        sessionProperties.setSummaryTriggerMessageCount(2);
        SessionContextApplicationService sessionService = new SessionContextApplicationService(
            new AgentScopeSessionMemoryProvider(),
            new RuleBasedSessionSummaryProvider(),
            sessionProperties
        );

        sessionService.recordTurn(new SessionTurnCommand(
            "query-1",
            "tenant-a",
            "kb-a",
            "session-1",
            "制度A是什么",
            "制度A要求先登记再审批"
        ));

        SessionContextResult contextResult = sessionService.loadContext(new SessionContextCommand(
            "query-2",
            "tenant-a",
            "kb-a",
            "session-1",
            "那复核是谁来做"
        ));

        PromptTemplateProvider promptTemplateProvider = mock(PromptTemplateProvider.class);
        AnswerProvider answerProvider = mock(AnswerProvider.class);
        AnswerProperties answerProperties = new AnswerProperties();

        when(promptTemplateProvider.renderAnswerPrompt(any(AnswerPromptCommand.class))).thenReturn("prompt");
        when(answerProvider.providerName()).thenReturn("deepseek");
        when(answerProvider.generate(any(AnswerProviderRequest.class)))
            .thenReturn(new AnswerProviderResult("由主管复核", "deepseek", "deepseek-chat"));

        AnswerApplicationService answerService = new AnswerApplicationService(promptTemplateProvider, answerProvider, answerProperties);

        AnswerResult result = answerService.answer(new AnswerCommand(
            "query-2",
            "tenant-a",
            "kb-a",
            "session-1",
            "那复核是谁来做",
            contextResult.getRecentMessages(),
            contextResult.getConversationSummary(),
            contextResult.getLongTermPreferences(),
            List.of(new CompressedDocumentContext(
                "doc-1",
                "tenant-a",
                "kb-a",
                List.of("chunk-2"),
                List.of("第一章"),
                "制度A说明.pdf",
                List.of("vector"),
                "制度A要求先登记再审批，并由主管复核。",
                32,
                0.93D
            ))
        ));

        var commandCaptor = forClass(AnswerPromptCommand.class);
        verify(promptTemplateProvider).renderAnswerPrompt(commandCaptor.capture());
        AnswerPromptCommand promptCommand = commandCaptor.getValue();

        assertThat(promptCommand.getRecentMessages()).contains("制度A是什么", "制度A要求先登记再审批");
        assertThat(promptCommand.getConversationSummary()).contains("制度A");
        assertThat(result.getAnswerText()).isEqualTo("由主管复核");
        assertThat(result.getCitations()).hasSize(1);
    }
}

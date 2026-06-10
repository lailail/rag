package com.xm.rag.retrieval.application;

import com.xm.rag.retrieval.domain.RetrievalCandidate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 重排命令对象。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RerankCommand {

    /**
     * 查询唯一标识。
     */
    private String queryId;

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
     * 用户当前问题。
     */
    private String question;

    /**
     * 待重排候选集。
     */
    private List<RetrievalCandidate> candidates;
}

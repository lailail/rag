package com.xm.rag.retrieval.application;

import com.xm.rag.retrieval.domain.RetrievalCandidate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 混合召回结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RecallResult {

    /**
     * 融合后的候选列表。
     */
    private List<RetrievalCandidate> candidates;

    /**
     * 本次是否实际执行了 lexical 召回。
     */
    private boolean lexicalUsed;

    /**
     * 本次是否实际执行了 vector 召回。
     */
    private boolean vectorUsed;
}

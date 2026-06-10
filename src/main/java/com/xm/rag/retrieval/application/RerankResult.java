package com.xm.rag.retrieval.application;

import com.xm.rag.retrieval.domain.RetrievalCandidate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * rerank 阶段输出结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RerankResult {

    /**
     * rerank 后的候选列表。
     */
    private List<RetrievalCandidate> candidates;

    /**
     * 本次是否走了回退逻辑。
     */
    private boolean fallbackUsed;

    /**
     * 本次使用的 rerank Provider 标识。
     */
    private String provider;
}

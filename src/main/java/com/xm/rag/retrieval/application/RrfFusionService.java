package com.xm.rag.retrieval.application;

import com.xm.rag.retrieval.domain.RetrievalCandidate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

/**
 * RRF 融合服务。
 */
@Service
public class RrfFusionService {

    /**
     * 执行 RRF 融合。
     *
     * @param lexicalCandidates lexical 候选
     * @param vectorCandidates vector 候选
     * @param rrfK RRF 常量 k
     * @param maxResultSize 最大返回条数
     * @return 融合后的候选
     */
    public List<RetrievalCandidate> fuse(List<RetrievalCandidate> lexicalCandidates,
                                         List<RetrievalCandidate> vectorCandidates,
                                         int rrfK,
                                         int maxResultSize) {
        Map<String, RetrievalCandidate> merged = new LinkedHashMap<>();

        mergeRouteCandidates(merged, lexicalCandidates, rrfK, true);
        mergeRouteCandidates(merged, vectorCandidates, rrfK, false);

        return merged.values()
            .stream()
            .sorted(Comparator.comparing(RetrievalCandidate::getRrfScore, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(RetrievalCandidate::getChunkId, Comparator.nullsLast(String::compareTo)))
            .limit(Math.max(maxResultSize, 0))
            .toList();
    }

    /**
     * 合并单一路由候选并累计 RRF 分数。
     *
     * @param merged 汇总映射
     * @param routeCandidates 单一路由候选
     * @param rrfK RRF 常量 k
     * @param lexicalRoute 是否为 lexical 路由
     */
    private void mergeRouteCandidates(Map<String, RetrievalCandidate> merged,
                                      List<RetrievalCandidate> routeCandidates,
                                      int rrfK,
                                      boolean lexicalRoute) {
        if (routeCandidates == null) {
            return;
        }
        for (int index = 0; index < routeCandidates.size(); index++) {
            RetrievalCandidate routeCandidate = routeCandidates.get(index);
            if (routeCandidate == null || routeCandidate.getChunkId() == null || routeCandidate.getChunkId().isBlank()) {
                continue;
            }

            RetrievalCandidate mergedCandidate = merged.computeIfAbsent(routeCandidate.getChunkId(), key -> copyCandidate(routeCandidate));
            double rrfScore = mergedCandidate.getRrfScore() == null ? 0D : mergedCandidate.getRrfScore();
            mergedCandidate.setRrfScore(rrfScore + (1D / (rrfK + index + 1)));

            if (lexicalRoute) {
                mergedCandidate.setLexicalScore(routeCandidate.getLexicalScore());
            } else {
                mergedCandidate.setVectorScore(routeCandidate.getVectorScore());
            }

            mergedCandidate.setSources(mergeSources(mergedCandidate.getSources(), routeCandidate.getSources()));
            mergedCandidate.setChunkIds(mergeChunkIds(mergedCandidate.getChunkIds(), routeCandidate.getChunkIds(), routeCandidate.getChunkId()));
        }
    }

    /**
     * 复制候选对象，避免直接修改原始路由结果。
     *
     * @param candidate 原始候选
     * @return 复制后的候选
     */
    private RetrievalCandidate copyCandidate(RetrievalCandidate candidate) {
        return new RetrievalCandidate(
            candidate.getChunkId(),
            mergeChunkIds(candidate.getChunkIds(), null, candidate.getChunkId()),
            candidate.getDocumentId(),
            candidate.getTenantId(),
            candidate.getKbId(),
            candidate.getParentChunkId(),
            candidate.getChunkType(),
            candidate.getChunkOrder(),
            candidate.getSectionPath(),
            candidate.getFileName(),
            candidate.getContentText(),
            candidate.getContentLength(),
            candidate.getTokenCount(),
            mergeSources(candidate.getSources(), null),
            candidate.getLexicalScore(),
            candidate.getVectorScore(),
            candidate.getRrfScore(),
            candidate.getRerankScore(),
            candidate.getChunkStrategyVersion(),
            candidate.getEmbeddingVersion(),
            candidate.getIndexVersion()
        );
    }

    /**
     * 合并来源列表。
     *
     * @param first 第一组来源
     * @param second 第二组来源
     * @return 去重后的来源列表
     */
    private List<String> mergeSources(List<String> first, List<String> second) {
        Set<String> values = new LinkedHashSet<>();
        appendNonBlank(values, first);
        appendNonBlank(values, second);
        return new ArrayList<>(values);
    }

    /**
     * 合并块标识列表。
     *
     * @param first 第一组块标识
     * @param second 第二组块标识
     * @param chunkId 当前块标识
     * @return 去重后的块标识列表
     */
    private List<String> mergeChunkIds(List<String> first, List<String> second, String chunkId) {
        Set<String> values = new LinkedHashSet<>();
        appendNonBlank(values, first);
        appendNonBlank(values, second);
        if (chunkId != null && !chunkId.isBlank()) {
            values.add(chunkId);
        }
        return new ArrayList<>(values);
    }

    /**
     * 追加非空白元素。
     *
     * @param target 目标集合
     * @param values 值列表
     */
    private void appendNonBlank(Set<String> target, List<String> values) {
        if (values == null) {
            return;
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                target.add(value);
            }
        }
    }
}

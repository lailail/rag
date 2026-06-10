package com.xm.rag.retrieval.application;

import com.xm.rag.retrieval.domain.RetrievalCandidate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * 候选整形服务。
 */
@Service
public class CandidateNormalizationService {

    /**
     * 对候选结果执行文档级去重和相邻块整形。
     *
     * @param candidates 原始候选
     * @param maxChunksPerDocument 单文档最大保留块数
     * @param adjacentChunkWindow 相邻块窗口
     * @return 整形后的候选
     */
    public List<RetrievalCandidate> normalize(List<RetrievalCandidate> candidates,
                                              int maxChunksPerDocument,
                                              int adjacentChunkWindow) {
        if (candidates == null || candidates.isEmpty()) {
            return List.of();
        }

        List<RetrievalCandidate> sortedCandidates = candidates.stream()
            .filter(candidate -> candidate != null && candidate.getChunkId() != null && !candidate.getChunkId().isBlank())
            .sorted(Comparator.comparing(RetrievalCandidate::getRrfScore, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(RetrievalCandidate::getChunkOrder, Comparator.nullsLast(Integer::compareTo))
                .thenComparing(RetrievalCandidate::getChunkId))
            .toList();

        List<RetrievalCandidate> mergedCandidates = mergeAdjacentCandidates(sortedCandidates, adjacentChunkWindow);
        return limitPerDocument(mergedCandidates, maxChunksPerDocument);
    }

    /**
     * 合并同文档内相邻命中的块。
     *
     * @param candidates 已排序候选
     * @param adjacentChunkWindow 相邻块窗口
     * @return 合并后的候选
     */
    private List<RetrievalCandidate> mergeAdjacentCandidates(List<RetrievalCandidate> candidates, int adjacentChunkWindow) {
        List<RetrievalCandidate> mergedCandidates = new ArrayList<>();
        for (RetrievalCandidate candidate : candidates) {
            RetrievalCandidate lastCandidate = mergedCandidates.isEmpty() ? null : mergedCandidates.get(mergedCandidates.size() - 1);
            if (canMerge(lastCandidate, candidate, adjacentChunkWindow)) {
                mergeInto(lastCandidate, candidate);
            } else {
                mergedCandidates.add(copyCandidate(candidate));
            }
        }
        return mergedCandidates;
    }

    /**
     * 对单文档候选数量进行限制。
     *
     * @param candidates 候选列表
     * @param maxChunksPerDocument 单文档最大保留块数
     * @return 限流后的候选
     */
    private List<RetrievalCandidate> limitPerDocument(List<RetrievalCandidate> candidates, int maxChunksPerDocument) {
        List<RetrievalCandidate> result = new ArrayList<>();
        java.util.Map<String, Integer> documentCounter = new java.util.LinkedHashMap<>();

        for (RetrievalCandidate candidate : candidates) {
            String documentId = candidate.getDocumentId() == null ? "unknown-document" : candidate.getDocumentId();
            int currentCount = documentCounter.getOrDefault(documentId, 0);
            if (currentCount >= maxChunksPerDocument) {
                continue;
            }
            result.add(candidate);
            documentCounter.put(documentId, currentCount + 1);
        }
        return result;
    }

    /**
     * 判断两个候选是否可以执行相邻块合并。
     *
     * @param previous 前一个候选
     * @param current 当前候选
     * @param adjacentChunkWindow 相邻块窗口
     * @return 是否可合并
     */
    private boolean canMerge(RetrievalCandidate previous, RetrievalCandidate current, int adjacentChunkWindow) {
        if (previous == null || current == null) {
            return false;
        }
        if (previous.getDocumentId() == null || !previous.getDocumentId().equals(current.getDocumentId())) {
            return false;
        }
        if (previous.getChunkOrder() == null || current.getChunkOrder() == null) {
            return false;
        }
        if (Math.abs(previous.getChunkOrder() - current.getChunkOrder()) > Math.max(adjacentChunkWindow, 0)) {
            return false;
        }
        if (previous.getSectionPath() == null || current.getSectionPath() == null) {
            return true;
        }
        return previous.getSectionPath().equals(current.getSectionPath());
    }

    /**
     * 将当前候选合并到前一个候选中。
     *
     * @param target 合并目标
     * @param source 待合并候选
     */
    private void mergeInto(RetrievalCandidate target, RetrievalCandidate source) {
        target.setChunkIds(mergeDistinctValues(target.getChunkIds(), source.getChunkIds(), source.getChunkId()));
        target.setSources(mergeDistinctValues(target.getSources(), source.getSources(), null));
        target.setContentText(mergeContent(target.getContentText(), source.getContentText()));
        target.setContentLength(sumInteger(target.getContentLength(), source.getContentLength()));
        target.setTokenCount(sumInteger(target.getTokenCount(), source.getTokenCount()));
        target.setLexicalScore(maxDouble(target.getLexicalScore(), source.getLexicalScore()));
        target.setVectorScore(maxDouble(target.getVectorScore(), source.getVectorScore()));
        target.setRrfScore(maxDouble(target.getRrfScore(), source.getRrfScore()));
        target.setChunkOrder(minInteger(target.getChunkOrder(), source.getChunkOrder()));
    }

    /**
     * 复制候选对象。
     *
     * @param candidate 原始候选
     * @return 复制对象
     */
    private RetrievalCandidate copyCandidate(RetrievalCandidate candidate) {
        return new RetrievalCandidate(
            candidate.getChunkId(),
            mergeDistinctValues(candidate.getChunkIds(), null, candidate.getChunkId()),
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
            mergeDistinctValues(candidate.getSources(), null, null),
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
     * 合并去重列表。
     *
     * @param first 第一组值
     * @param second 第二组值
     * @param extra 额外单值
     * @return 去重后的列表
     */
    private List<String> mergeDistinctValues(List<String> first, List<String> second, String extra) {
        Set<String> values = new LinkedHashSet<>();
        appendNonBlank(values, first);
        appendNonBlank(values, second);
        if (extra != null && !extra.isBlank()) {
            values.add(extra);
        }
        return new ArrayList<>(values);
    }

    /**
     * 追加非空白值。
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

    /**
     * 合并正文内容。
     *
     * @param first 第一段正文
     * @param second 第二段正文
     * @return 合并后的正文
     */
    private String mergeContent(String first, String second) {
        List<String> parts = new ArrayList<>();
        if (first != null && !first.isBlank()) {
            parts.add(first.trim());
        }
        if (second != null && !second.isBlank()) {
            String normalizedSecond = second.trim();
            if (parts.stream().noneMatch(normalizedSecond::equals)) {
                parts.add(normalizedSecond);
            }
        }
        return parts.stream().collect(Collectors.joining("\n"));
    }

    /**
     * 计算整数和。
     *
     * @param first 第一值
     * @param second 第二值
     * @return 求和值
     */
    private Integer sumInteger(Integer first, Integer second) {
        return (first == null ? 0 : first) + (second == null ? 0 : second);
    }

    /**
     * 取较小整数。
     *
     * @param first 第一值
     * @param second 第二值
     * @return 较小值
     */
    private Integer minInteger(Integer first, Integer second) {
        if (first == null) {
            return second;
        }
        if (second == null) {
            return first;
        }
        return Math.min(first, second);
    }

    /**
     * 取较大浮点值。
     *
     * @param first 第一值
     * @param second 第二值
     * @return 较大值
     */
    private Double maxDouble(Double first, Double second) {
        if (first == null) {
            return second;
        }
        if (second == null) {
            return first;
        }
        return Math.max(first, second);
    }
}

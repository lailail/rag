package com.xm.rag.retrieval.application;

import com.xm.rag.retrieval.domain.RetrievalCandidate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * 上下文压缩服务。
 */
@Service
public class ContextCompressionService {

    /**
     * 将 rerank 结果压缩为文档级上下文。
     *
     * @param candidates rerank 后候选
     * @param documentLimit 文档数上限
     * @param tokenBudget token 预算
     * @param adjacentChunkWindow 相邻块窗口
     * @return 压缩结果
     */
    public CompressionResult compress(List<RetrievalCandidate> candidates,
                                      int documentLimit,
                                      int tokenBudget,
                                      int adjacentChunkWindow) {
        if (candidates == null || candidates.isEmpty()) {
            return new CompressionResult(List.of(), 0, false);
        }

        List<CompressedDocumentContext> aggregatedDocuments = aggregateDocuments(candidates, adjacentChunkWindow);
        List<CompressedDocumentContext> sortedDocuments = aggregatedDocuments.stream()
            .sorted(Comparator.comparing(CompressedDocumentContext::getRerankScore, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(CompressedDocumentContext::getDocumentId, Comparator.nullsLast(String::compareTo)))
            .limit(Math.max(documentLimit, 0))
            .toList();

        List<CompressedDocumentContext> resultDocuments = new ArrayList<>();
        int remainingBudget = Math.max(tokenBudget, 0);

        for (CompressedDocumentContext document : sortedDocuments) {
            if (remainingBudget <= 0) {
                break;
            }
            CompressedDocumentContext trimmedDocument = trimToBudget(document, remainingBudget);
            if (trimmedDocument.getTokenCount() == null || trimmedDocument.getTokenCount() <= 0) {
                continue;
            }
            resultDocuments.add(trimmedDocument);
            remainingBudget -= trimmedDocument.getTokenCount();
        }

        int totalTokenCount = resultDocuments.stream()
            .map(CompressedDocumentContext::getTokenCount)
            .filter(value -> value != null)
            .mapToInt(Integer::intValue)
            .sum();
        return new CompressionResult(resultDocuments, totalTokenCount, false);
    }

    /**
     * 先按文档聚合，再在文档内做相邻块合并。
     *
     * @param candidates 原始候选
     * @param adjacentChunkWindow 相邻块窗口
     * @return 文档级上下文列表
     */
    private List<CompressedDocumentContext> aggregateDocuments(List<RetrievalCandidate> candidates, int adjacentChunkWindow) {
        Map<String, List<RetrievalCandidate>> grouped = candidates.stream()
            .filter(candidate -> candidate != null && candidate.getDocumentId() != null && !candidate.getDocumentId().isBlank())
            .collect(Collectors.groupingBy(
                RetrievalCandidate::getDocumentId,
                LinkedHashMap::new,
                Collectors.toList()
            ));

        List<CompressedDocumentContext> results = new ArrayList<>();
        for (Map.Entry<String, List<RetrievalCandidate>> entry : grouped.entrySet()) {
            List<RetrievalCandidate> mergedCandidates = mergeAdjacentCandidates(entry.getValue(), adjacentChunkWindow);
            results.add(toCompressedDocument(mergedCandidates));
        }
        return results;
    }

    /**
     * 合并同文档内相邻块。
     *
     * @param candidates 文档内候选
     * @param adjacentChunkWindow 相邻块窗口
     * @return 合并后的候选
     */
    private List<RetrievalCandidate> mergeAdjacentCandidates(List<RetrievalCandidate> candidates, int adjacentChunkWindow) {
        List<RetrievalCandidate> sorted = candidates.stream()
            .sorted(Comparator.comparing(RetrievalCandidate::getChunkOrder, Comparator.nullsLast(Integer::compareTo))
                .thenComparing(RetrievalCandidate::getChunkId, Comparator.nullsLast(String::compareTo)))
            .toList();

        List<RetrievalCandidate> results = new ArrayList<>();
        for (RetrievalCandidate candidate : sorted) {
            RetrievalCandidate last = results.isEmpty() ? null : results.get(results.size() - 1);
            if (canMerge(last, candidate, adjacentChunkWindow)) {
                mergeInto(last, candidate);
            } else {
                results.add(copyCandidate(candidate));
            }
        }
        return results;
    }

    /**
     * 判断是否可执行相邻块合并。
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
        if (!safeEquals(previous.getDocumentId(), current.getDocumentId())) {
            return false;
        }
        if (previous.getChunkOrder() == null || current.getChunkOrder() == null) {
            return false;
        }
        if (Math.abs(previous.getChunkOrder() - current.getChunkOrder()) > Math.max(adjacentChunkWindow, 0)) {
            return false;
        }
        return safeEquals(previous.getSectionPath(), current.getSectionPath());
    }

    /**
     * 将当前候选合并到目标候选。
     *
     * @param target 合并目标
     * @param source 待合并候选
     */
    private void mergeInto(RetrievalCandidate target, RetrievalCandidate source) {
        target.setChunkIds(mergeDistinct(target.getChunkIds(), source.getChunkIds(), source.getChunkId()));
        target.setSources(mergeDistinct(target.getSources(), source.getSources(), null));
        target.setContentText(joinDistinctContent(target.getContentText(), source.getContentText()));
        target.setTokenCount(sumInteger(target.getTokenCount(), source.getTokenCount()));
        target.setContentLength(sumInteger(target.getContentLength(), source.getContentLength()));
        target.setRerankScore(maxDouble(target.getRerankScore(), source.getRerankScore()));
        target.setRrfScore(maxDouble(target.getRrfScore(), source.getRrfScore()));
    }

    /**
     * 将合并后的候选列表转换为文档级上下文。
     *
     * @param candidates 文档内候选
     * @return 文档级上下文
     */
    private CompressedDocumentContext toCompressedDocument(List<RetrievalCandidate> candidates) {
        RetrievalCandidate first = candidates.get(0);
        List<String> allChunkIds = new ArrayList<>();
        List<String> allSectionPaths = new ArrayList<>();
        List<String> allSources = new ArrayList<>();
        List<String> texts = new ArrayList<>();
        int totalTokenCount = 0;
        Double topScore = null;

        for (RetrievalCandidate candidate : candidates) {
            allChunkIds = mergeDistinct(allChunkIds, candidate.getChunkIds(), candidate.getChunkId());
            allSectionPaths = mergeDistinct(allSectionPaths, List.of(candidate.getSectionPath()), null);
            allSources = mergeDistinct(allSources, candidate.getSources(), null);
            if (candidate.getContentText() != null && !candidate.getContentText().isBlank()) {
                texts.add(candidate.getContentText().trim());
            }
            totalTokenCount += candidate.getTokenCount() == null ? estimateTokens(candidate.getContentText()) : candidate.getTokenCount();
            topScore = maxDouble(topScore, candidate.getRerankScore() == null ? candidate.getRrfScore() : candidate.getRerankScore());
        }

        return new CompressedDocumentContext(
            first.getDocumentId(),
            first.getTenantId(),
            first.getKbId(),
            allChunkIds,
            allSectionPaths,
            first.getFileName(),
            allSources,
            String.join("\n\n", texts),
            totalTokenCount,
            topScore
        );
    }

    /**
     * 按预算裁剪单个文档上下文。
     *
     * @param document 原始文档上下文
     * @param remainingBudget 剩余预算
     * @return 裁剪后的文档上下文
     */
    private CompressedDocumentContext trimToBudget(CompressedDocumentContext document, int remainingBudget) {
        int currentTokens = document.getTokenCount() == null ? estimateTokens(document.getContentText()) : document.getTokenCount();
        if (currentTokens <= remainingBudget) {
            return document;
        }
        if (remainingBudget <= 0) {
            return new CompressedDocumentContext(
                document.getDocumentId(),
                document.getTenantId(),
                document.getKbId(),
                document.getChunkIds(),
                document.getSectionPaths(),
                document.getFileName(),
                document.getSources(),
                "",
                0,
                document.getRerankScore()
            );
        }

        String content = document.getContentText() == null ? "" : document.getContentText();
        int contentLength = content.length();
        int targetLength = Math.max(1, (int) Math.floor((double) remainingBudget / Math.max(currentTokens, 1) * contentLength));
        String trimmedContent = content.substring(0, Math.min(targetLength, contentLength)).trim();
        if (targetLength < contentLength) {
            trimmedContent = trimmedContent + "...";
        }

        return new CompressedDocumentContext(
            document.getDocumentId(),
            document.getTenantId(),
            document.getKbId(),
            document.getChunkIds(),
            document.getSectionPaths(),
            document.getFileName(),
            document.getSources(),
            trimmedContent,
            remainingBudget,
            document.getRerankScore()
        );
    }

    /**
     * 复制候选对象。
     *
     * @param candidate 原始候选
     * @return 复制后的候选
     */
    private RetrievalCandidate copyCandidate(RetrievalCandidate candidate) {
        return new RetrievalCandidate(
            candidate.getChunkId(),
            mergeDistinct(candidate.getChunkIds(), null, candidate.getChunkId()),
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
            mergeDistinct(candidate.getSources(), null, null),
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
    private List<String> mergeDistinct(List<String> first, List<String> second, String extra) {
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
     * @param values 原始值列表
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
     * 合并正文并去重。
     *
     * @param first 第一段正文
     * @param second 第二段正文
     * @return 合并后的正文
     */
    private String joinDistinctContent(String first, String second) {
        List<String> parts = new ArrayList<>();
        if (first != null && !first.isBlank()) {
            parts.add(first.trim());
        }
        if (second != null && !second.isBlank()) {
            String normalized = second.trim();
            if (parts.stream().noneMatch(normalized::equals)) {
                parts.add(normalized);
            }
        }
        return String.join("\n", parts);
    }

    /**
     * 估算 token 数量。
     *
     * @param content 正文内容
     * @return 估算 token 数量
     */
    private int estimateTokens(String content) {
        if (content == null || content.isBlank()) {
            return 0;
        }
        return Math.max(1, content.trim().length() / 2);
    }

    /**
     * 整数求和。
     *
     * @param first 第一值
     * @param second 第二值
     * @return 求和值
     */
    private Integer sumInteger(Integer first, Integer second) {
        return (first == null ? 0 : first) + (second == null ? 0 : second);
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

    /**
     * 安全比较字符串。
     *
     * @param first 第一值
     * @param second 第二值
     * @return 是否相等
     */
    private boolean safeEquals(String first, String second) {
        if (first == null) {
            return second == null;
        }
        return first.equals(second);
    }
}

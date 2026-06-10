package com.xm.rag.retrieval.infrastructure;

import co.elastic.clients.elasticsearch._types.KnnQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import com.xm.rag.index.application.IndexProperties;
import com.xm.rag.retrieval.application.RecallCommand;
import com.xm.rag.retrieval.domain.RetrievalCandidate;
import com.xm.rag.retrieval.domain.RetrievalFilter;
import com.xm.rag.retrieval.port.ChunkRecallRepository;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.mapping.IndexCoordinates;
import org.springframework.stereotype.Component;

/**
 * 基于 ElasticsearchOperations 的切块召回仓储。
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "rag.retrieval", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ElasticsearchChunkRecallRepository implements ChunkRecallRepository {

    private final ElasticsearchOperations operations;
    private final IndexProperties indexProperties;

    /**
     * 构造召回仓储。
     *
     * @param operations Elasticsearch 操作端口
     * @param indexProperties 索引配置
     */
    public ElasticsearchChunkRecallRepository(ElasticsearchOperations operations,
                                              IndexProperties indexProperties) {
        this.operations = operations;
        this.indexProperties = indexProperties;
    }

    @Override
    public List<RetrievalCandidate> lexicalRecall(RecallCommand command, int topK) {
        Query query = Query.of(q -> q.bool(bool -> bool
            .must(must -> must.match(match -> match.field("contentText").query(command.getSearchQuery())))
            .filter(buildFilterQueries(command.getFilters()))
        ));

        NativeQuery nativeQuery = NativeQuery.builder()
            .withQuery(query)
            .withPageable(PageRequest.of(0, topK))
            .build();

        List<SearchHit<Map>> searchHits = operations.search(
            nativeQuery,
            Map.class,
            IndexCoordinates.of(indexProperties.getChunkIndexName())
        ).getSearchHits();

        return searchHits.stream()
            .map(hit -> toCandidate(hit, "lexical"))
            .toList();
    }

    @Override
    public List<RetrievalCandidate> vectorRecall(RecallCommand command, List<Double> queryVector, int topK) {
        List<Float> vector = queryVector.stream()
            .map(Double::floatValue)
            .toList();

        KnnQuery knnQuery = new KnnQuery.Builder()
            .field("embedding")
            .queryVector(vector)
            .k(topK)
            .numCandidates(Math.max(topK * 2, topK))
            .filter(buildFilterQueries(command.getFilters()))
            .build();

        NativeQuery nativeQuery = NativeQuery.builder()
            .withQuery(Query.of(query -> query.knn(knnQuery)))
            .withPageable(PageRequest.of(0, topK))
            .build();

        List<SearchHit<Map>> searchHits = operations.search(
            nativeQuery,
            Map.class,
            IndexCoordinates.of(indexProperties.getChunkIndexName())
        ).getSearchHits();

        return searchHits.stream()
            .map(hit -> toCandidate(hit, "vector"))
            .toList();
    }

    /**
     * 构造 ES 过滤条件列表。
     *
     * @param filter 过滤条件
     * @return ES 过滤条件
     */
    private List<Query> buildFilterQueries(RetrievalFilter filter) {
        List<Query> filters = new ArrayList<>();
        if (filter == null) {
            return filters;
        }

        appendTermFilter(filters, "tenantId", filter.getTenantId());
        appendTermFilter(filters, "kbId", filter.getKbId());
        appendTermsFilter(filters, "documentId", filter.getDocumentIds());
        appendTermsFilter(filters, "fileName", filter.getFileNames());
        appendTermsFilter(filters, "sectionPath", filter.getSectionPaths());
        return filters;
    }

    /**
     * 追加单值 term 过滤。
     *
     * @param filters 过滤列表
     * @param field 字段名
     * @param value 字段值
     */
    private void appendTermFilter(List<Query> filters, String field, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        filters.add(Query.of(query -> query.term(term -> term.field(field).value(value))));
    }

    /**
     * 追加多值 terms 过滤。
     *
     * @param filters 过滤列表
     * @param field 字段名
     * @param values 字段值列表
     */
    private void appendTermsFilter(List<Query> filters, String field, List<String> values) {
        if (values == null || values.isEmpty()) {
            return;
        }
        List<String> sanitizedValues = values.stream()
            .filter(value -> value != null && !value.isBlank())
            .distinct()
            .toList();
        if (sanitizedValues.isEmpty()) {
            return;
        }

        filters.add(Query.of(query -> query.terms(terms -> terms.field(field)
            .terms(termsValue -> termsValue.value(
                sanitizedValues.stream()
                    .map(value -> co.elastic.clients.elasticsearch._types.FieldValue.of(value))
                    .toList()
            ))
        )));
    }

    /**
     * 将 ES 命中结果转换为统一候选对象。
     *
     * @param hit ES 命中结果
     * @param source 来源类型
     * @return 统一候选对象
     */
    private RetrievalCandidate toCandidate(SearchHit<Map> hit, String source) {
        Map<?, ?> content = hit.getContent();
        String chunkId = asString(content.get("chunkId"));
        String contentText = asString(content.get("contentText"));
        List<String> sources = new ArrayList<>();
        sources.add(source);

        return new RetrievalCandidate(
            chunkId,
            new ArrayList<>(Set.of(chunkId)),
            asString(content.get("documentId")),
            asString(content.get("tenantId")),
            asString(content.get("kbId")),
            asString(content.get("parentChunkId")),
            asString(content.get("chunkType")),
            asInteger(content.get("chunkOrder")),
            asString(content.get("sectionPath")),
            asString(content.get("fileName")),
            contentText,
            asInteger(content.get("contentLength")),
            contentText == null ? 0 : contentText.length(),
            sources,
            "lexical".equals(source) ? Double.valueOf(hit.getScore()) : null,
            "vector".equals(source) ? Double.valueOf(hit.getScore()) : null,
            null,
            null,
            asString(content.get("chunkStrategyVersion")),
            asString(content.get("embeddingVersion")),
            asString(content.get("indexVersion"))
        );
    }

    /**
     * 转换为字符串。
     *
     * @param value 原始值
     * @return 字符串值
     */
    private String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    /**
     * 转换为整数。
     *
     * @param value 原始值
     * @return 整数值
     */
    private Integer asInteger(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        return Integer.parseInt(String.valueOf(value));
    }
}

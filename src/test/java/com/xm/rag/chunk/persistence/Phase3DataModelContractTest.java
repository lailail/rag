package com.xm.rag.chunk.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.baomidou.mybatisplus.annotation.TableName;
import com.xm.rag.chunk.persistence.entity.ChunkMetaEntity;
import com.xm.rag.embedding.persistence.entity.ChunkVectorIndexEntity;
import com.xm.rag.upload.persistence.entity.IndexTaskEntity;
import java.lang.reflect.Field;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/**
 * Phase 3 数据模型约束测试。
 */
class Phase3DataModelContractTest {

    /**
     * 验证切块元数据实体具备最小字段集合。
     */
    @Test
    void shouldContainRequiredFieldsOnChunkMetaEntity() {
        assertThat(ChunkMetaEntity.class.getAnnotation(TableName.class)).isNotNull();
        assertThat(ChunkMetaEntity.class.getAnnotation(TableName.class).value()).isEqualTo("chunk_meta");
        assertThat(fieldNamesOf(ChunkMetaEntity.class)).contains(
            "id",
            "tenantId",
            "kbId",
            "documentId",
            "fileName",
            "parentChunkId",
            "chunkType",
            "chunkOrder",
            "sectionPath",
            "pageStart",
            "pageEnd",
            "contentText",
            "contentLength",
            "tokenCount",
            "chunkStrategyVersion",
            "createdAt",
            "updatedAt"
        );
    }

    /**
     * 验证向量索引元数据实体具备最小字段集合。
     */
    @Test
    void shouldContainRequiredFieldsOnChunkVectorIndexEntity() {
        assertThat(ChunkVectorIndexEntity.class.getAnnotation(TableName.class)).isNotNull();
        assertThat(ChunkVectorIndexEntity.class.getAnnotation(TableName.class).value()).isEqualTo("chunk_vector_index");
        assertThat(fieldNamesOf(ChunkVectorIndexEntity.class)).contains(
            "id",
            "tenantId",
            "kbId",
            "documentId",
            "chunkId",
            "embeddingModel",
            "embeddingVersion",
            "vectorDimension",
            "indexVersion",
            "createdAt",
            "updatedAt"
        );
    }

    /**
     * 验证索引任务实体已经能承载 Phase 3 所需的任务类型。
     */
    @Test
    void shouldExposePhase3TaskTypeConstantsOnIndexTaskEntity() {
        assertThat(IndexTaskEntity.TASK_TYPE_PARSE).isEqualTo("parse");
        assertThat(IndexTaskEntity.TASK_TYPE_CHUNK).isEqualTo("chunk");
        assertThat(IndexTaskEntity.TASK_TYPE_EMBED).isEqualTo("embed");
        assertThat(IndexTaskEntity.TASK_TYPE_INDEX).isEqualTo("index");
    }

    /**
     * 提取字段名集合，便于断言实体结构。
     *
     * @param type 目标类型
     * @return 字段名数组
     */
    private String[] fieldNamesOf(Class<?> type) {
        return Arrays.stream(type.getDeclaredFields())
            .map(Field::getName)
            .toArray(String[]::new);
    }
}

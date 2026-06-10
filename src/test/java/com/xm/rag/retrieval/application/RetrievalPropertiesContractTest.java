package com.xm.rag.retrieval.application;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * 检索配置默认值契约测试。
 */
class RetrievalPropertiesContractTest {

    /**
     * 验证 Phase 4 任务一约定的默认配置值。
     */
    @Test
    void shouldExposePhase4DefaultRetrievalSettings() {
        RetrievalProperties properties = new RetrievalProperties();
        assertThat(properties.isEnabled()).isTrue();
        assertThat(properties.isRewriteEnabled()).isTrue();
        assertThat(properties.isLexicalEnabled()).isTrue();
        assertThat(properties.isVectorEnabled()).isTrue();
        assertThat(properties.isRerankEnabled()).isTrue();
        assertThat(properties.isCompressionEnabled()).isTrue();
        assertThat(properties.getLexicalTopK()).isEqualTo(30);
        assertThat(properties.getVectorTopK()).isEqualTo(30);
        assertThat(properties.getRrfK()).isEqualTo(60);
        assertThat(properties.getRerankCandidateTopK()).isEqualTo(24);
        assertThat(properties.getRerankResultTopK()).isEqualTo(10);
        assertThat(properties.getMaxChunksPerDocument()).isEqualTo(4);
        assertThat(properties.getCompressedDocumentLimit()).isEqualTo(4);
        assertThat(properties.getContextTokenBudget()).isEqualTo(2500);
        assertThat(properties.getAdjacentChunkWindow()).isEqualTo(1);
    }
}

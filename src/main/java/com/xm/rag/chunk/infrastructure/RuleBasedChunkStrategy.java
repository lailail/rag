package com.xm.rag.chunk.infrastructure;

import com.xm.rag.chunk.application.ChunkProperties;
import com.xm.rag.chunk.application.ChunkSourceDocument;
import com.xm.rag.chunk.domain.ChunkDocument;
import com.xm.rag.chunk.domain.ChunkType;
import com.xm.rag.chunk.port.ChunkStrategy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * 基于规则的结构优先切块策略。
 */
@Component
public class RuleBasedChunkStrategy implements ChunkStrategy {

    /**
     * 根结构路径。
     */
    private static final String ROOT_SECTION_PATH = "ROOT";

    @Override
    public List<ChunkDocument> chunk(ChunkSourceDocument sourceDocument, ChunkProperties properties) {
        List<SectionBlock> sectionBlocks = parseSections(sourceDocument.getContentText());
        List<ChunkDocument> chunks = new ArrayList<>();
        int chunkOrder = 1;

        for (SectionBlock sectionBlock : sectionBlocks) {
            List<String> parentTexts = splitIntoParents(sectionBlock.content(), properties.getParentChunkMaxCharacters());
            for (String parentText : parentTexts) {
                String parentChunkId = UUID.randomUUID().toString();
                chunks.add(new ChunkDocument(
                    parentChunkId,
                    sourceDocument.getTenantId(),
                    sourceDocument.getKbId(),
                    sourceDocument.getDocumentId(),
                    sourceDocument.getFileName(),
                    null,
                    ChunkType.PARENT,
                    chunkOrder++,
                    sectionBlock.sectionPath(),
                    null,
                    null,
                    parentText,
                    parentText.length(),
                    parentText.length(),
                    properties.getStrategyVersion()
                ));

                List<String> childTexts = splitIntoChildren(
                    parentText,
                    properties.getChildChunkMaxCharacters(),
                    properties.getChildChunkOverlapCharacters()
                );
                for (String childText : childTexts) {
                    chunks.add(new ChunkDocument(
                        UUID.randomUUID().toString(),
                        sourceDocument.getTenantId(),
                        sourceDocument.getKbId(),
                        sourceDocument.getDocumentId(),
                        sourceDocument.getFileName(),
                        parentChunkId,
                        ChunkType.CHILD,
                        chunkOrder++,
                        sectionBlock.sectionPath(),
                        null,
                        null,
                        childText,
                        childText.length(),
                        childText.length(),
                        properties.getStrategyVersion()
                    ));
                }
            }
        }
        return chunks;
    }

    /**
     * 解析文档章节块。
     *
     * @param content 文档全文
     * @return 章节块列表
     */
    private List<SectionBlock> parseSections(String content) {
        List<SectionBlock> sections = new ArrayList<>();
        String currentHeading = ROOT_SECTION_PATH;
        List<String> paragraphBuffer = new ArrayList<>();

        for (String rawLine : content.split("\\R")) {
            String line = rawLine.trim();
            if (line.isEmpty()) {
                continue;
            }
            if (isHeading(line)) {
                flushSection(sections, currentHeading, paragraphBuffer);
                currentHeading = line;
                continue;
            }
            paragraphBuffer.add(line);
        }
        flushSection(sections, currentHeading, paragraphBuffer);
        return sections;
    }

    /**
     * 刷新章节缓冲区。
     *
     * @param sections 章节集合
     * @param sectionPath 当前结构路径
     * @param paragraphBuffer 段落缓冲区
     */
    private void flushSection(List<SectionBlock> sections, String sectionPath, List<String> paragraphBuffer) {
        if (paragraphBuffer.isEmpty()) {
            return;
        }
        sections.add(new SectionBlock(sectionPath, String.join("\n", paragraphBuffer)));
        paragraphBuffer.clear();
    }

    /**
     * 判断是否为标题行。
     *
     * @param line 文本行
     * @return 是否为标题
     */
    private boolean isHeading(String line) {
        return line.matches("^第[一二三四五六七八九十百千万0-9]+[章节篇条].*")
            || line.matches("^[0-9]+(\\.[0-9]+)*\\s+.*")
            || line.matches("^[一二三四五六七八九十]+[、.]?.*");
    }

    /**
     * 按父块长度切分文本。
     *
     * @param content 原始文本
     * @param maxCharacters 最大字符数
     * @return 父块文本列表
     */
    private List<String> splitIntoParents(String content, int maxCharacters) {
        return splitByWindow(content, maxCharacters, 0);
    }

    /**
     * 按子块长度和 overlap 切分文本。
     *
     * @param content 原始文本
     * @param maxCharacters 最大字符数
     * @param overlapCharacters 重叠字符数
     * @return 子块文本列表
     */
    private List<String> splitIntoChildren(String content, int maxCharacters, int overlapCharacters) {
        return splitByWindow(content, maxCharacters, overlapCharacters);
    }

    /**
     * 采用滑动窗口切分文本。
     *
     * @param content 原始文本
     * @param maxCharacters 最大字符数
     * @param overlapCharacters 重叠字符数
     * @return 切分结果
     */
    private List<String> splitByWindow(String content, int maxCharacters, int overlapCharacters) {
        List<String> segments = new ArrayList<>();
        if (content.length() <= maxCharacters) {
            segments.add(content);
            return segments;
        }

        int start = 0;
        int step = Math.max(1, maxCharacters - Math.max(0, overlapCharacters));
        while (start < content.length()) {
            int end = Math.min(content.length(), start + maxCharacters);
            segments.add(content.substring(start, end));
            if (end >= content.length()) {
                break;
            }
            start += step;
        }
        return segments;
    }

    /**
     * 章节块。
     *
     * @param sectionPath 结构路径
     * @param content 章节内容
     */
    private static class SectionBlock {

        /**
         * 结构路径。
         */
        private final String sectionPath;

        /**
         * 章节内容。
         */
        private final String content;

        /**
         * 构造章节块。
         *
         * @param sectionPath 结构路径
         * @param content 章节内容
         */
        private SectionBlock(String sectionPath, String content) {
            this.sectionPath = sectionPath;
            this.content = content;
        }

        /**
         * 返回结构路径。
         *
         * @return 结构路径
         */
        private String sectionPath() {
            return sectionPath;
        }

        /**
         * 返回章节内容。
         *
         * @return 章节内容
         */
        private String content() {
            return content;
        }
    }
}

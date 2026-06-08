package com.xm.rag.chunk.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 文档解析完成后发往切块链路的事件。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DocumentParsedEvent {

    /**
     * 租户 ID。
     */
    private String tenantId;

    /**
     * 知识库 ID。
     */
    private String kbId;

    /**
     * 文档 ID。
     */
    private String documentId;

    /**
     * 切块任务 ID。
     */
    private String chunkTaskId;
}

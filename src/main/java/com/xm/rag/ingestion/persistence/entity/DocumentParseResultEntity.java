package com.xm.rag.ingestion.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 文档解析结果实体。
 */
@Data
@TableName("document_parse_result")
public class DocumentParseResultEntity {

    /**
     * 解析结果主键。
     */
    @TableId(type = IdType.INPUT)
    private String id;
    /**
     * 关联文档标识。
     */
    private String documentId;
    /**
     * 租户标识。
     */
    private String tenantId;
    /**
     * 知识库标识。
     */
    private String kbId;
    /**
     * 解析器名称。
     */
    private String parserName;
    /**
     * 解析出的纯文本内容。
     */
    private String contentText;
    /**
     * 解析文本长度。
     */
    private Integer contentLength;
    /**
     * 解析元数据 JSON。
     */
    private String metadataJson;
    /**
     * 是否应用了 OCR。
     */
    private Boolean ocrApplied;
    /**
     * 解析状态。
     */
    private String parseStatus;
    /**
     * 解析结果创建时间。
     */
    private LocalDateTime createdAt;
    /**
     * 解析结果最后更新时间。
     */
    private LocalDateTime updatedAt;
}

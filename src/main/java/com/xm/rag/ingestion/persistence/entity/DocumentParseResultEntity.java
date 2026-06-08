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

    @TableId(type = IdType.INPUT)
    private String id;
    private String documentId;
    private String tenantId;
    private String kbId;
    private String parserName;
    private String contentText;
    private Integer contentLength;
    private String metadataJson;
    private Boolean ocrApplied;
    private String parseStatus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

package com.xm.rag.upload.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 文档实体。
 */
@Data
@TableName("document")
public class DocumentEntity {

    @TableId(type = IdType.INPUT)
    private String id;
    private String tenantId;
    private String kbId;
    private String fileName;
    private String mimeType;
    private String minioBucket;
    private String minioObjectKey;
    private Long fileSize;
    private String docStatus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

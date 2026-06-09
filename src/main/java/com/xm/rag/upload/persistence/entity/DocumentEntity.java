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

    /**
     * 文档主键。
     */
    @TableId(type = IdType.INPUT)
    private String id;
    /**
     * 租户标识。
     */
    private String tenantId;
    /**
     * 知识库标识。
     */
    private String kbId;
    /**
     * 文档原始文件名。
     */
    private String fileName;
    /**
     * 文档 MIME 类型。
     */
    private String mimeType;
    /**
     * 文档所在 MinIO 存储桶。
     */
    private String minioBucket;
    /**
     * 文档在 MinIO 中的对象键。
     */
    private String minioObjectKey;
    /**
     * 文档大小，单位字节。
     */
    private Long fileSize;
    /**
     * 文档处理状态。
     */
    private String docStatus;
    /**
     * 文档创建时间。
     */
    private LocalDateTime createdAt;
    /**
     * 文档最后更新时间。
     */
    private LocalDateTime updatedAt;
}

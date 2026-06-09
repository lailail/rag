package com.xm.rag.upload.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 上传会话持久化实体。
 */
@Data
@TableName("upload_session")
public class UploadSessionEntity {

    /**
     * 上传会话主键。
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
     * MinIO 存储桶名称。
     */
    private String bucket;
    /**
     * 原始文件名。
     */
    private String fileName;
    /**
     * 文件 MIME 类型。
     */
    private String contentType;
    /**
     * 文件总大小，单位字节。
     */
    private Long fileSize;
    /**
     * 单个分片大小，单位字节。
     */
    private Long partSize;
    /**
     * 分片总数量。
     */
    private Integer partCount;
    /**
     * 最终合并对象的 MinIO 键。
     */
    private String finalObjectKey;
    /**
     * 临时分片对象前缀。
     */
    private String tempObjectPrefix;
    /**
     * 上传会话状态。
     */
    private String status;
    /**
     * 上传会话过期时间。
     */
    private LocalDateTime expiresAt;
    /**
     * 上传会话创建时间。
     */
    private LocalDateTime createdAt;
    /**
     * 上传会话最后更新时间。
     */
    private LocalDateTime updatedAt;
}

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

    @TableId(type = IdType.INPUT)
    private String id;
    private String tenantId;
    private String kbId;
    private String bucket;
    private String fileName;
    private String contentType;
    private Long fileSize;
    private Long partSize;
    private Integer partCount;
    private String finalObjectKey;
    private String tempObjectPrefix;
    private String status;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

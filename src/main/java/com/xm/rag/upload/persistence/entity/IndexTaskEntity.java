package com.xm.rag.upload.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 索引任务实体。
 */
@Data
@TableName("index_task")
public class IndexTaskEntity {

    @TableId(type = IdType.INPUT)
    private String id;
    private String tenantId;
    private String kbId;
    private String documentId;
    private String taskType;
    private String taskStatus;
    private Integer retryCount;
    private String failureReason;
    private String triggerSource;
    private LocalDateTime nextRetryAt;
    private LocalDateTime deadLetteredAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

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

    /**
     * 解析任务类型。
     */
    public static final String TASK_TYPE_PARSE = "parse";

    /**
     * 切块任务类型。
     */
    public static final String TASK_TYPE_CHUNK = "chunk";

    /**
     * 向量化任务类型。
     */
    public static final String TASK_TYPE_EMBED = "embed";

    /**
     * 索引写入任务类型。
     */
    public static final String TASK_TYPE_INDEX = "index";

    /**
     * 任务主键。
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
     * 关联文档标识。
     */
    private String documentId;
    /**
     * 任务类型。
     */
    private String taskType;
    /**
     * 任务状态。
     */
    private String taskStatus;
    /**
     * 当前重试次数。
     */
    private Integer retryCount;
    /**
     * 最近一次失败原因。
     */
    private String failureReason;
    /**
     * 触发来源。
     */
    private String triggerSource;
    /**
     * 下一次允许重试时间。
     */
    private LocalDateTime nextRetryAt;
    /**
     * 进入死信时间。
     */
    private LocalDateTime deadLetteredAt;
    /**
     * 任务创建时间。
     */
    private LocalDateTime createdAt;
    /**
     * 任务最后更新时间。
     */
    private LocalDateTime updatedAt;
}

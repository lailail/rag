package com.xm.rag.chunk.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 文档切块元数据实体。
 */
@Data
@TableName("chunk_meta")
public class ChunkMetaEntity {

    /**
     * 切块主键。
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
     * 原始文件名，用于文件名级检索过滤。
     */
    private String fileName;
    /**
     * 父块标识，父块自身可为空。
     */
    private String parentChunkId;
    /**
     * 切块类型，例如父块或子块。
     */
    private String chunkType;
    /**
     * 文档内切块顺序。
     */
    private Integer chunkOrder;
    /**
     * 标题层级或结构路径。
     */
    private String sectionPath;
    /**
     * 起始页码。
     */
    private Integer pageStart;
    /**
     * 结束页码。
     */
    private Integer pageEnd;
    /**
     * 切块正文内容。
     */
    private String contentText;
    /**
     * 切块文本长度。
     */
    private Integer contentLength;
    /**
     * 切块 token 数量。
     */
    private Integer tokenCount;
    /**
     * 切块策略版本号。
     */
    private String chunkStrategyVersion;
    /**
     * 切块记录创建时间。
     */
    private LocalDateTime createdAt;
    /**
     * 切块记录最后更新时间。
     */
    private LocalDateTime updatedAt;
}

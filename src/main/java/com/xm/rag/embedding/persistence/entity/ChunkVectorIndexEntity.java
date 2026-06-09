package com.xm.rag.embedding.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 切块向量索引元数据实体。
 */
@Data
@TableName("chunk_vector_index")
public class ChunkVectorIndexEntity {

    /**
     * 向量索引元数据主键。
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
     * 关联切块标识。
     */
    private String chunkId;
    /**
     * 使用的 embedding 模型名称。
     */
    private String embeddingModel;
    /**
     * embedding 版本号。
     */
    private String embeddingVersion;
    /**
     * 向量维度。
     */
    private Integer vectorDimension;
    /**
     * 索引版本号。
     */
    private String indexVersion;
    /**
     * 向量索引元数据创建时间。
     */
    private LocalDateTime createdAt;
    /**
     * 向量索引元数据最后更新时间。
     */
    private LocalDateTime updatedAt;
}

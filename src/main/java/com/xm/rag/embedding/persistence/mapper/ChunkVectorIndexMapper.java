package com.xm.rag.embedding.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xm.rag.embedding.persistence.entity.ChunkVectorIndexEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 切块向量索引元数据 Mapper。
 */
@Mapper
public interface ChunkVectorIndexMapper extends BaseMapper<ChunkVectorIndexEntity> {
}

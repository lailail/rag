package com.xm.rag.chunk.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xm.rag.chunk.persistence.entity.ChunkMetaEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 切块元数据 Mapper。
 */
@Mapper
public interface ChunkMetaMapper extends BaseMapper<ChunkMetaEntity> {
}

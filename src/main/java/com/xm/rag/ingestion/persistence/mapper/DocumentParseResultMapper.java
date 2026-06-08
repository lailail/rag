package com.xm.rag.ingestion.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xm.rag.ingestion.persistence.entity.DocumentParseResultEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 文档解析结果 Mapper。
 */
@Mapper
public interface DocumentParseResultMapper extends BaseMapper<DocumentParseResultEntity> {
}

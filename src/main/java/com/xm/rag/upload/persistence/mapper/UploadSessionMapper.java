package com.xm.rag.upload.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xm.rag.upload.persistence.entity.UploadSessionEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 上传会话 Mapper。
 */
@Mapper
public interface UploadSessionMapper extends BaseMapper<UploadSessionEntity> {
}

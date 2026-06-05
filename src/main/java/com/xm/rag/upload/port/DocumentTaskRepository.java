package com.xm.rag.upload.port;

import com.xm.rag.upload.domain.DocumentIndexTaskIds;
import com.xm.rag.upload.domain.UploadSession;

/**
 * 文档与索引任务仓储端口。
 */
public interface DocumentTaskRepository {

    /**
     * 创建文档记录和索引任务记录。
     *
     * @param session 上传会话
     * @return 文档与任务 ID
     */
    DocumentIndexTaskIds createDocumentAndTask(UploadSession session);
}

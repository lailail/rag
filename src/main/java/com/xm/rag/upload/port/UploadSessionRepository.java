package com.xm.rag.upload.port;

import com.xm.rag.upload.domain.UploadSession;
import java.util.Optional;

/**
 * 上传会话仓储端口。
 */
public interface UploadSessionRepository {

    /**
     * 保存会话。
     *
     * @param session 会话对象
     */
    void save(UploadSession session);

    /**
     * 按 ID 查询会话。
     *
     * @param sessionId 会话 ID
     * @return 会话
     */
    Optional<UploadSession> findById(String sessionId);

    /**
     * 更新会话。
     *
     * @param session 会话对象
     */
    void update(UploadSession session);
}

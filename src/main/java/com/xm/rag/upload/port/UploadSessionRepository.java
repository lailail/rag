package com.xm.rag.upload.port;

import com.xm.rag.upload.domain.UploadSession;
import java.time.Instant;
import java.util.List;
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

    /**
     * 查询已经过期且仍需清理的上传会话。
     *
     * @param now 当前时间
     * @param limit 批量数量
     * @return 过期会话列表
     */
    List<UploadSession> findExpiredSessions(Instant now, int limit);
}

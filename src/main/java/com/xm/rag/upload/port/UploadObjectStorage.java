package com.xm.rag.upload.port;

import com.xm.rag.upload.domain.PartUploadDescriptor;
import com.xm.rag.upload.domain.UploadSession;
import java.util.List;

/**
 * 上传对象存储端口。
 */
public interface UploadObjectStorage {

    /**
     * 为上传会话准备所有分片的上传地址。
     *
     * @param session 上传会话
     * @return 分片上传描述
     */
    List<PartUploadDescriptor> preparePartUpload(UploadSession session);

    /**
     * 将所有临时分片对象合并为最终对象。
     *
     * @param session 上传会话
     */
    void composeUploadedParts(UploadSession session);

    /**
     * 清理上传会话对应的临时分片对象。
     *
     * @param session 上传会话
     */
    void cleanupTemporaryParts(UploadSession session);
}

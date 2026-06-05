package com.xm.rag.upload.domain;

/**
 * 上传会话状态。
 */
public enum UploadSessionStatus {
    INITIATED,
    UPLOADING,
    COMPOSED,
    COMPLETED,
    FAILED
}

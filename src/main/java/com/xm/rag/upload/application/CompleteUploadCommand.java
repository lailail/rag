package com.xm.rag.upload.application;

/**
 * 完成上传命令。
 *
 * @param uploadSessionId 上传会话 ID
 */
public record CompleteUploadCommand(String uploadSessionId) {
}

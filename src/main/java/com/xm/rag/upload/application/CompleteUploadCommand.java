package com.xm.rag.upload.application;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 完成上传命令。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompleteUploadCommand {

    /**
     * 上传会话 ID。
     */
    private String uploadSessionId;
}

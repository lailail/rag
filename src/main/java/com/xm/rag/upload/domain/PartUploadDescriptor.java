package com.xm.rag.upload.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 分片上传描述。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PartUploadDescriptor {

    /**
     * 分片号。
     */
    private int partNumber;

    /**
     * 临时对象键。
     */
    private String objectKey;

    /**
     * 预签名上传地址。
     */
    private String uploadUrl;
}

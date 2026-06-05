package com.xm.rag.upload.domain;

/**
 * 分片上传描述。
 *
 * @param partNumber 分片号
 * @param objectKey 临时对象键
 * @param uploadUrl 预签名上传地址
 */
public record PartUploadDescriptor(
    int partNumber,
    String objectKey,
    String uploadUrl
) {
}

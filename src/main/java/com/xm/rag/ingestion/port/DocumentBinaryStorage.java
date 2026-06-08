package com.xm.rag.ingestion.port;

import java.io.InputStream;

/**
 * 文档二进制读取端口。
 */
public interface DocumentBinaryStorage {

    /**
     * 打开指定对象的输入流。
     *
     * @param bucket 桶名
     * @param objectKey 对象键
     * @return 对象输入流
     */
    InputStream openStream(String bucket, String objectKey);
}

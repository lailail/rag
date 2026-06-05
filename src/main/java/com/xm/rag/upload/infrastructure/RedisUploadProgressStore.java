package com.xm.rag.upload.infrastructure;

import com.xm.rag.upload.port.UploadProgressStore;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 基于 Redis bitmap 的上传进度存储。
 */
@Component
@ConditionalOnProperty(prefix = "rag.upload", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RedisUploadProgressStore implements UploadProgressStore {

    private final StringRedisTemplate stringRedisTemplate;

    /**
     * 构造存储实现。
     *
     * @param stringRedisTemplate Redis 模板
     */
    public RedisUploadProgressStore(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Override
    public void initialize(String uploadSessionId, int partCount) {
        stringRedisTemplate.delete(bitmapKey(uploadSessionId));
        stringRedisTemplate.opsForValue().setBit(bitmapKey(uploadSessionId), Math.max(partCount - 1, 0), false);
    }

    @Override
    public void markPartCompleted(String uploadSessionId, int partNumber, String etag) {
        stringRedisTemplate.opsForValue().setBit(bitmapKey(uploadSessionId), partNumber - 1L, true);
    }

    @Override
    public long countUploadedParts(String uploadSessionId, int partCount) {
        Long count = stringRedisTemplate.execute((RedisCallback<Long>) connection ->
            connection.stringCommands().bitCount(bitmapKey(uploadSessionId).getBytes()));
        return count != null ? count : 0L;
    }

    private String bitmapKey(String uploadSessionId) {
        return "rag:upload:" + uploadSessionId + ":bitmap";
    }
}

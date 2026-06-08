package com.xm.rag.upload.infrastructure;

import com.xm.rag.upload.port.UploadProgressStore;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * 基于 Redis bitmap 的上传进度存储。
 */
@Slf4j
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
        String key = bitmapKey(uploadSessionId);
        try {
            stringRedisTemplate.delete(key);
            stringRedisTemplate.opsForValue().setBit(key, Math.max(partCount - 1, 0), false);
            log.info("初始化上传进度位图 sessionId={} redisKey={} partCount={}", uploadSessionId, key, partCount);
        } catch (Exception exception) {
            log.error("初始化上传进度位图失败 sessionId={} redisKey={} partCount={}", uploadSessionId, key, partCount, exception);
            throw new IllegalStateException("初始化上传进度位图失败", exception);
        }
    }

    @Override
    public void markPartCompleted(String uploadSessionId, int partNumber, String etag) {
        String key = bitmapKey(uploadSessionId);
        try {
            stringRedisTemplate.opsForValue().setBit(key, partNumber - 1L, true);
            log.info("标记上传分片完成 sessionId={} redisKey={} partNumber={} etag={}", uploadSessionId, key, partNumber, etag);
        } catch (Exception exception) {
            log.error("标记上传分片完成失败 sessionId={} redisKey={} partNumber={} etag={}", uploadSessionId, key, partNumber, etag, exception);
            throw new IllegalStateException("标记上传分片完成失败", exception);
        }
    }

    @Override
    public long countUploadedParts(String uploadSessionId, int partCount) {
        String key = bitmapKey(uploadSessionId);
        try {
            Long count = stringRedisTemplate.execute((RedisCallback<Long>) connection ->
                connection.stringCommands().bitCount(key.getBytes()));
            long uploadedCount = count != null ? count : 0L;
            log.info("统计上传分片数量 sessionId={} redisKey={} uploadedPartCount={} totalPartCount={}",
                uploadSessionId,
                key,
                uploadedCount,
                partCount
            );
            return uploadedCount;
        } catch (Exception exception) {
            log.error("统计上传分片数量失败 sessionId={} redisKey={} totalPartCount={}", uploadSessionId, key, partCount, exception);
            throw new IllegalStateException("统计上传分片数量失败", exception);
        }
    }

    private String bitmapKey(String uploadSessionId) {
        return "rag:upload:" + uploadSessionId + ":bitmap";
    }
}

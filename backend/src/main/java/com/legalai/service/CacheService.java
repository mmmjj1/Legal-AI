package com.legalai.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@ConditionalOnBean(RedisTemplate.class)
public class CacheService {

    private final RedisTemplate<String, Object> redisTemplate;

    public CacheService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    private static final String ANALYSIS_PREFIX = "analysis:";
    private static final String EMBEDDING_PREFIX = "embedding:";
    private static final long DEFAULT_TTL_HOURS = 24;

    public void cacheAnalysisResult(String analysisId, Object result) {
        String key = ANALYSIS_PREFIX + analysisId;
        redisTemplate.opsForValue().set(key, result, DEFAULT_TTL_HOURS, TimeUnit.HOURS);
        log.debug("Cached analysis result: {}", analysisId);
    }

    public Object getCachedAnalysisResult(String analysisId) {
        String key = ANALYSIS_PREFIX + analysisId;
        return redisTemplate.opsForValue().get(key);
    }

    public void cacheEmbedding(String textHash, float[] embedding) {
        String key = EMBEDDING_PREFIX + textHash;
        redisTemplate.opsForValue().set(key, embedding, 7, TimeUnit.DAYS);
    }

    public float[] getCachedEmbedding(String textHash) {
        String key = EMBEDDING_PREFIX + textHash;
        Object cached = redisTemplate.opsForValue().get(key);
        if (cached instanceof float[]) {
            return (float[]) cached;
        }
        return null;
    }

    public void invalidateAnalysis(String analysisId) {
        redisTemplate.delete(ANALYSIS_PREFIX + analysisId);
    }
}

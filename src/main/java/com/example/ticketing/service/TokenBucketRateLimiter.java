package com.example.ticketing.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TokenBucketRateLimiter {

    private static final Logger logger = LoggerFactory.getLogger(TokenBucketRateLimiter.class);

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private RedisScript<Long> tokenBucketScript;

    /**
     * 요청이 허용되는지 확인
     */
    public boolean isAllowed(String key, int capacity, int refillRate, int requestedTokens) {
        String redisKey = "token_bucket:" + key;
        long currentTime = System.currentTimeMillis() / 1000; // 초 단위

        logger.info("Rate limit check - Key: {}, Capacity: {}, RefillRate: {}, RequestedTokens: {}",
                key, capacity, refillRate, requestedTokens);

        try {
            Long result = redisTemplate.execute(
                    tokenBucketScript,
                    List.of(redisKey),
                    String.valueOf(capacity),
                    String.valueOf(refillRate),
                    String.valueOf(currentTime),
                    String.valueOf(requestedTokens)
            );

            boolean allowed = result != null && result == 1;

            logger.info("Rate limit result - Key: {}, Allowed: {}, Result: {}", key, allowed, result);

            // 실패한 경우 강제로 차단하기 위해 false 반환 (Fail Closed)
            if (result == null) {
                logger.error("Redis script returned null for key: {}", key);
                return false; // 에러 시 차단
            }

            return allowed;
        } catch (Exception e) {
            logger.error("Rate limiter error for key: " + key, e);

            // 급박한 상황에서는 간단한 in-memory 카운터로 대체
            return simpleRateLimit(key, capacity);
        }
    }

    /**
     * Redis 실패 시 간단한 대체 Rate Limiter
     */
    private final java.util.concurrent.ConcurrentHashMap<String, Integer> simpleCounters =
            new java.util.concurrent.ConcurrentHashMap<>();

    private boolean simpleRateLimit(String key, int capacity) {
        // 간단한 카운터 기반 Rate Limit
        int count = simpleCounters.merge(key, 1, Integer::sum);

        logger.warn("Using simple rate limiter - Key: {}, Count: {}, Capacity: {}", key, count, capacity);

        if (count > capacity) {
            logger.warn("Simple rate limit exceeded - Key: {}, Count: {}", key, count);
            return false;
        }

        // 30초마다 카운터 리셋
        if (count == 1) {
            new java.util.Timer().schedule(new java.util.TimerTask() {
                @Override
                public void run() {
                    simpleCounters.remove(key);
                    logger.info("Simple counter reset for key: {}", key);
                }
            }, 30000);
        }

        return true;
    }

    /**
     * 기본 1개 토큰 요청
     */
    public boolean isAllowed(String key, int capacity, int refillRate) {
        return isAllowed(key, capacity, refillRate, 1);
    }

    /**
     * 현재 버킷 상태 조회
     */
    public BucketStatus getBucketStatus(String key) {
        String redisKey = "token_bucket:" + key;
        try {
            List<Object> values = redisTemplate.opsForHash().multiGet(redisKey, List.of("tokens", "lastRefill"));

            Integer tokens = values.get(0) != null ? Integer.valueOf(values.get(0).toString()) : null;
            Long lastRefill = values.get(1) != null ? Long.valueOf(values.get(1).toString()) : null;

            logger.debug("Bucket status - Key: {}, Tokens: {}, LastRefill: {}", key, tokens, lastRefill);

            return new BucketStatus(tokens, lastRefill);
        } catch (Exception e) {
            logger.error("Error getting bucket status for key: " + key, e);
            return new BucketStatus(null, null);
        }
    }

    /**
     * 버킷 상태 정보
     */
    public static class BucketStatus {
        private final Integer tokens;
        private final Long lastRefill;

        public BucketStatus(Integer tokens, Long lastRefill) {
            this.tokens = tokens;
            this.lastRefill = lastRefill;
        }

        public Integer getTokens() { return tokens; }
        public Long getLastRefill() { return lastRefill; }

        @Override
        public String toString() {
            return String.format("BucketStatus{tokens=%d, lastRefill=%d}", tokens, lastRefill);
        }
    }
}
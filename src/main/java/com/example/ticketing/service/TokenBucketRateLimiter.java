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
     * @param key 식별자 (user_id, ip 등)
     * @param capacity 버킷 용량
     * @param refillRate 초당 토큰 보충 개수
     * @param requestedTokens 요청할 토큰 개수 (기본 1개)
     * @return 허용 여부
     */
    public boolean isAllowed(String key, int capacity, int refillRate, int requestedTokens) {
        String redisKey = "token_bucket:" + key;
        long currentTime = System.currentTimeMillis() / 1000; // 초 단위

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

            logger.debug("Rate limit check - Key: {}, Capacity: {}, RefillRate: {}, RequestedTokens: {}, Allowed: {}",
                    key, capacity, refillRate, requestedTokens, allowed);

            return allowed;
        } catch (Exception e) {
            logger.error("Rate limiter error for key: " + key, e);
            // 에러 발생 시 요청 허용 (Fail Open)
            return true;
        }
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
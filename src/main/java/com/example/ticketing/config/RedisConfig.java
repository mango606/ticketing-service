package com.example.ticketing.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
public class RedisConfig {

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);

        // String 직렬화
        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());

        // JSON 직렬화 (Spring Boot 3.x 호환)
        GenericJackson2JsonRedisSerializer jsonSerializer = new GenericJackson2JsonRedisSerializer();
        template.setValueSerializer(jsonSerializer);
        template.setHashValueSerializer(jsonSerializer);

        // 기본 직렬화 설정
        template.setDefaultSerializer(new StringRedisSerializer());
        template.setEnableDefaultSerializer(false);

        template.afterPropertiesSet();
        return template;
    }

    @Bean
    public RedisScript<Long> tokenBucketScript() {
        String script = """
            local key = KEYS[1]
            local capacity = tonumber(ARGV[1])
            local refillRate = tonumber(ARGV[2])
            local currentTime = tonumber(ARGV[3])
            local requestedTokens = tonumber(ARGV[4])
            
            -- 현재 토큰 정보 가져오기
            local bucket = redis.call('HMGET', key, 'tokens', 'lastRefill')
            local tokens = tonumber(bucket[1]) or capacity
            local lastRefill = tonumber(bucket[2]) or currentTime
            
            -- 토큰 보충 계산
            local tokensToAdd = math.floor((currentTime - lastRefill) * refillRate)
            tokens = math.min(capacity, tokens + tokensToAdd)
            
            -- 요청된 토큰 수만큼 사용 가능한지 확인
            if tokens >= requestedTokens then
                -- 토큰 소모
                tokens = tokens - requestedTokens
                
                -- Redis에 업데이트
                redis.call('HMSET', key, 'tokens', tokens, 'lastRefill', currentTime)
                redis.call('EXPIRE', key, 3600) -- 1시간 TTL
                
                return 1 -- 허용
            else
                -- 현재 상태만 업데이트 (토큰은 소모하지 않음)
                redis.call('HMSET', key, 'tokens', tokens, 'lastRefill', currentTime)
                redis.call('EXPIRE', key, 3600)
                
                return 0 -- 거부
            end
            """;
        return RedisScript.of(script, Long.class);
    }
}
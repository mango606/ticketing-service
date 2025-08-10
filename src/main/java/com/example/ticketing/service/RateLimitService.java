package com.example.ticketing.service;

import com.example.ticketing.config.RateLimitConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import jakarta.servlet.http.HttpServletRequest;

@Service
public class RateLimitService {

    private static final Logger logger = LoggerFactory.getLogger(RateLimitService.class);

    @Autowired
    private TokenBucketRateLimiter tokenBucketLimiter;

    @Autowired
    private RateLimitConfig rateLimitConfig;

    /**
     * 티켓 구매 요청 제한 확인
     */
    public boolean isTicketPurchaseAllowed(String userId) {
        RateLimitConfig.TicketPurchase config = rateLimitConfig.getTicketPurchase();
        String key = "ticket_purchase:" + userId;

        return tokenBucketLimiter.isAllowed(
                key,
                config.getCapacity(),
                config.getRefillRate()
        );
    }

    /**
     * 일반 사용자 요청 제한 확인
     */
    public boolean isUserRequestAllowed(String userId) {
        RateLimitConfig.UserRequest config = rateLimitConfig.getUserRequest();
        String key = "user_request:" + userId;

        return tokenBucketLimiter.isAllowed(
                key,
                config.getCapacity(),
                config.getRefillRate()
        );
    }

    /**
     * IP 기반 요청 제한 (익명 사용자)
     */
    public boolean isIpRequestAllowed(String ipAddress) {
        // IP 기반으로는 더 엄격한 제한 적용
        String key = "ip_request:" + ipAddress;

        return tokenBucketLimiter.isAllowed(key, 20, 5); // 20개 용량, 초당 5개 보충
    }

    /**
     * HttpServletRequest에서 클라이언트 IP 추출
     */
    public String getClientIpAddress(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty() && !"unknown".equalsIgnoreCase(xForwardedFor)) {
            return xForwardedFor.split(",")[0].trim();
        }

        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty() && !"unknown".equalsIgnoreCase(xRealIp)) {
            return xRealIp;
        }

        return request.getRemoteAddr();
    }

    /**
     * 현재 사용자의 버킷 상태 조회
     */
    public TokenBucketRateLimiter.BucketStatus getUserBucketStatus(String userId, String type) {
        String key = type + ":" + userId;
        return tokenBucketLimiter.getBucketStatus(key);
    }
}
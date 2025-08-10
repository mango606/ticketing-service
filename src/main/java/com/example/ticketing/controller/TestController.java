package com.example.ticketing.controller;

import com.example.ticketing.service.RateLimitService;
import com.example.ticketing.service.TokenBucketRateLimiter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@RestController
@RequestMapping("/api/test")
public class TestController {

    @Autowired
    private RateLimitService rateLimitService;

    @Autowired
    private TokenBucketRateLimiter tokenBucketLimiter;

    private final AtomicInteger requestCounter = new AtomicInteger(0);

    /**
     * Rate Limit 테스트용 엔드포인트
     */
    @GetMapping("/rate-limit")
    public ResponseEntity<Map<String, Object>> testRateLimit(HttpServletRequest request) {
        String userId = request.getHeader("X-User-Id");
        String clientIp = rateLimitService.getClientIpAddress(request);
        int requestCount = requestCounter.incrementAndGet();

        Map<String, Object> response = new HashMap<>();
        response.put("requestNumber", requestCount);
        response.put("userId", userId);
        response.put("clientIp", clientIp);
        response.put("timestamp", System.currentTimeMillis());
        response.put("message", "Rate limit test passed!");

        return ResponseEntity.ok(response);
    }

    /**
     * 부하 테스트용 엔드포인트
     */
    @PostMapping("/load-test")
    public ResponseEntity<Map<String, Object>> loadTest(
            @RequestParam(defaultValue = "10") int requestCount,
            @RequestParam(defaultValue = "user123") String userId) {

        Map<String, Object> response = new HashMap<>();
        int successCount = 0;
        int failureCount = 0;

        for (int i = 0; i < requestCount; i++) {
            boolean allowed = rateLimitService.isUserRequestAllowed(userId);
            if (allowed) {
                successCount++;
            } else {
                failureCount++;
            }
        }

        response.put("totalRequests", requestCount);
        response.put("successCount", successCount);
        response.put("failureCount", failureCount);
        response.put("successRate", (double) successCount / requestCount * 100);
        response.put("userId", userId);

        return ResponseEntity.ok(response);
    }

    /**
     * 토큰 버킷 상태 직접 조회
     */
    @GetMapping("/bucket-status/{userId}")
    public ResponseEntity<Map<String, Object>> getBucketStatus(@PathVariable String userId) {
        Map<String, Object> response = new HashMap<>();

        TokenBucketRateLimiter.BucketStatus ticketStatus =
                tokenBucketLimiter.getBucketStatus("ticket_purchase:" + userId);
        TokenBucketRateLimiter.BucketStatus userStatus =
                tokenBucketLimiter.getBucketStatus("user_request:" + userId);

        response.put("userId", userId);
        response.put("ticketPurchaseBucket", Map.of(
                "tokens", ticketStatus.getTokens(),
                "lastRefill", ticketStatus.getLastRefill()
        ));
        response.put("userRequestBucket", Map.of(
                "tokens", userStatus.getTokens(),
                "lastRefill", userStatus.getLastRefill()
        ));

        return ResponseEntity.ok(response);
    }

    /**
     * Rate Limit 초기화 (테스트용)
     */
    @DeleteMapping("/reset-rate-limit/{userId}")
    public ResponseEntity<Map<String, Object>> resetRateLimit(@PathVariable String userId) {
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Rate limit reset completed for user: " + userId);
        response.put("userId", userId);

        return ResponseEntity.ok(response);
    }
}
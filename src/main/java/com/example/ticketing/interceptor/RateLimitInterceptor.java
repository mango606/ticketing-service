package com.example.ticketing.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.ticketing.service.RateLimitService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final Logger logger = LoggerFactory.getLogger(RateLimitInterceptor.class);

    @Autowired
    private RateLimitService rateLimitService;

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {

        String requestURI = request.getRequestURI();
        String method = request.getMethod();

        // 강제 로깅 - 인터셉터가 실행되는지 확인
        logger.info("=== RATE LIMIT INTERCEPTOR STARTED === URI: {}, Method: {}", requestURI, method);

        // Health check는 제외
        if (requestURI.contains("/actuator/health") || requestURI.contains("/api/health")) {
            logger.debug("Health check - skipping rate limit");
            return true;
        }

        // 사용자 ID 추출
        String userId = extractUserId(request);
        String clientIp = rateLimitService.getClientIpAddress(request);

        logger.info("Rate limit check - UserId: {}, IP: {}, URI: {}", userId, clientIp, requestURI);

        boolean allowed = true;
        String limitType = "";

        try {
            // 티켓 구매 API는 엄격한 제한
            if (requestURI.contains("/tickets/purchase")) {
                limitType = "ticket_purchase";
                if (userId != null) {
                    logger.info("Checking TICKET PURCHASE rate limit for user: {}", userId);
                    allowed = rateLimitService.isTicketPurchaseAllowed(userId);
                } else {
                    logger.info("Checking TICKET PURCHASE rate limit for IP: {}", clientIp);
                    allowed = rateLimitService.isIpRequestAllowed(clientIp);
                }
            }
            // 일반 API 요청
            else {
                limitType = "user_request";
                if (userId != null) {
                    logger.info("Checking USER REQUEST rate limit for user: {}", userId);
                    allowed = rateLimitService.isUserRequestAllowed(userId);
                } else {
                    logger.info("Checking IP REQUEST rate limit for IP: {}", clientIp);
                    allowed = rateLimitService.isIpRequestAllowed(clientIp);
                }
            }

            logger.info("Rate limit result - Allowed: {}, LimitType: {}, UserId: {}, IP: {}",
                    allowed, limitType, userId, clientIp);

        } catch (Exception e) {
            logger.error("Rate limit check failed - blocking request for safety", e);
            allowed = false; // 에러 시 차단
            limitType = "error";
        }

        if (!allowed) {
            logger.warn("🚨 RATE LIMIT EXCEEDED 🚨 - URI: {}, Method: {}, UserId: {}, IP: {}, LimitType: {}",
                    requestURI, method, userId, clientIp, limitType);

            sendRateLimitErrorResponse(response, limitType);
            return false;
        }

        logger.info("✅ Request ALLOWED - URI: {}, UserId: {}, IP: {}, LimitType: {}",
                requestURI, userId, clientIp, limitType);
        return true;
    }

    /**
     * 요청에서 사용자 ID 추출
     */
    private String extractUserId(HttpServletRequest request) {
        // 테스트를 위해 헤더에서 직접 추출
        String userId = request.getHeader("X-User-Id");

        logger.debug("Extracted userId from header: {}", userId);

        if (userId == null || userId.trim().isEmpty()) {
            // Authorization 헤더에서 JWT 토큰 파싱하는 로직이 들어갈 곳
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                // JWT 파싱 로직
                logger.debug("Found Authorization header but JWT parsing not implemented");
            }
        }

        return userId;
    }

    /**
     * Rate Limit 에러 응답 전송
     */
    private void sendRateLimitErrorResponse(HttpServletResponse response, String limitType)
            throws IOException {

        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("error", "RATE_LIMIT_EXCEEDED");
        errorResponse.put("message", "🚨 요청 한도를 초과했습니다! 잠시 후 다시 시도해주세요.");
        errorResponse.put("limitType", limitType);
        errorResponse.put("timestamp", System.currentTimeMillis());

        // Retry-After 헤더 추가
        response.setHeader("Retry-After", "60");

        String jsonResponse = objectMapper.writeValueAsString(errorResponse);
        response.getWriter().write(jsonResponse);

        logger.warn("Rate limit error response sent - LimitType: {}", limitType);
    }
}
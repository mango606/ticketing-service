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

        // Health check는 제외
        if (requestURI.contains("/actuator/health")) {
            return true;
        }

        // 사용자 ID 추출 (실제로는 JWT 토큰에서 추출)
        String userId = extractUserId(request);
        String clientIp = rateLimitService.getClientIpAddress(request);

        boolean allowed = true;
        String limitType = "";

        // 티켓 구매 API는 특별히 엄격한 제한
        if (requestURI.contains("/tickets/purchase")) {
            if (userId != null) {
                allowed = rateLimitService.isTicketPurchaseAllowed(userId);
                limitType = "ticket_purchase";
            } else {
                allowed = rateLimitService.isIpRequestAllowed(clientIp);
                limitType = "ip_request";
            }
        }
        // 일반 API 요청
        else {
            if (userId != null) {
                allowed = rateLimitService.isUserRequestAllowed(userId);
                limitType = "user_request";
            } else {
                allowed = rateLimitService.isIpRequestAllowed(clientIp);
                limitType = "ip_request";
            }
        }

        if (!allowed) {
            logger.warn("Rate limit exceeded - URI: {}, Method: {}, UserId: {}, IP: {}, LimitType: {}",
                    requestURI, method, userId, clientIp, limitType);

            sendRateLimitErrorResponse(response, limitType);
            return false;
        }

        logger.debug("Request allowed - URI: {}, UserId: {}, IP: {}, LimitType: {}",
                requestURI, userId, clientIp, limitType);
        return true;
    }

    /**
     * 요청에서 사용자 ID 추출
     * 실제 운영에서는 JWT 토큰을 파싱해야 함
     */
    private String extractUserId(HttpServletRequest request) {
        // 테스트를 위해 헤더에서 직접 추출
        String userId = request.getHeader("X-User-Id");

        if (userId == null || userId.trim().isEmpty()) {
            // Authorization 헤더에서 JWT 토큰 파싱하는 로직이 들어갈 곳
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                // JWT 파싱 로직
                // userId = parseJwtToken(authHeader.substring(7));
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
        errorResponse.put("message", "요청 한도를 초과했습니다. 잠시 후 다시 시도해주세요.");
        errorResponse.put("limitType", limitType);
        errorResponse.put("timestamp", System.currentTimeMillis());

        // Retry-After 헤더 추가
        response.setHeader("Retry-After", "60");

        String jsonResponse = objectMapper.writeValueAsString(errorResponse);
        response.getWriter().write(jsonResponse);
    }
}
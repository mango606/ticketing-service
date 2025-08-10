package com.example.ticketing.controller;

import com.example.ticketing.service.RateLimitService;
import com.example.ticketing.service.TokenBucketRateLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private static final Logger logger = LoggerFactory.getLogger(TicketController.class);

    @Autowired
    private RateLimitService rateLimitService;

    @GetMapping
    public ResponseEntity<Map<String, Object>> getTickets() {
        Map<String, Object> response = new HashMap<>();
        response.put("tickets", generateMockTickets());
        response.put("message", "티켓 목록 조회 성공");

        return ResponseEntity.ok(response);
    }

    @PostMapping("/purchase")
    public ResponseEntity<Map<String, Object>> purchaseTicket(
            @RequestBody TicketPurchaseRequest request,
            HttpServletRequest httpRequest) {

        String userId = httpRequest.getHeader("X-User-Id");
        String clientIp = rateLimitService.getClientIpAddress(httpRequest);

        logger.info("Ticket purchase attempt - UserId: {}, IP: {}, TicketId: {}",
                userId, clientIp, request.getTicketId());

        boolean purchaseSuccess = simulateTicketPurchase(request.getTicketId());

        Map<String, Object> response = new HashMap<>();

        if (purchaseSuccess) {
            response.put("success", true);
            response.put("message", "티켓 구매가 완료되었습니다.");
            response.put("ticketId", request.getTicketId());
            response.put("purchaseId", "PUR_" + System.currentTimeMillis());

            logger.info("Ticket purchase successful - UserId: {}, TicketId: {}", userId, request.getTicketId());
        } else {
            response.put("success", false);
            response.put("message", "티켓이 매진되었습니다.");

            logger.warn("Ticket purchase failed - sold out - UserId: {}, TicketId: {}", userId, request.getTicketId());
        }

        return ResponseEntity.ok(response);
    }

    @GetMapping("/rate-limit-status")
    public ResponseEntity<Map<String, Object>> getRateLimitStatus(HttpServletRequest request) {
        String userId = request.getHeader("X-User-Id");

        Map<String, Object> response = new HashMap<>();

        if (userId != null) {
            TokenBucketRateLimiter.BucketStatus ticketStatus =
                    rateLimitService.getUserBucketStatus(userId, "ticket_purchase");
            TokenBucketRateLimiter.BucketStatus userStatus =
                    rateLimitService.getUserBucketStatus(userId, "user_request");

            response.put("userId", userId);
            response.put("ticketPurchaseStatus", createStatusMap(ticketStatus));
            response.put("userRequestStatus", createStatusMap(userStatus));
        } else {
            String clientIp = rateLimitService.getClientIpAddress(request);
            TokenBucketRateLimiter.BucketStatus ipStatus =
                    rateLimitService.getUserBucketStatus(clientIp, "ip_request");

            response.put("clientIp", clientIp);
            response.put("ipRequestStatus", createStatusMap(ipStatus));
        }

        return ResponseEntity.ok(response);
    }

    private boolean simulateTicketPurchase(String ticketId) {
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        return ThreadLocalRandom.current().nextDouble() < 0.7;
    }

    private Object generateMockTickets() {
        return Map.of(
                "concert1", Map.of(
                        "id", "TICKET_001",
                        "name", "IU 콘서트 2025",
                        "date", "2025-09-15",
                        "venue", "잠실 올림픽 주경기장",
                        "price", 120000,
                        "available", true
                ),
                "concert2", Map.of(
                        "id", "TICKET_002",
                        "name", "BTS 월드투어",
                        "date", "2025-10-20",
                        "venue", "서울월드컵경기장",
                        "price", 180000,
                        "available", true
                )
        );
    }

    private Map<String, Object> createStatusMap(TokenBucketRateLimiter.BucketStatus status) {
        Map<String, Object> statusMap = new HashMap<>();
        statusMap.put("tokens", status.getTokens());
        statusMap.put("lastRefill", status.getLastRefill());
        return statusMap;
    }

    public static class TicketPurchaseRequest {
        private String ticketId;
        private int quantity = 1;

        public String getTicketId() { return ticketId; }
        public void setTicketId(String ticketId) { this.ticketId = ticketId; }

        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
    }
}
package com.example.ticketing.controller;

import com.example.ticketing.config.RateLimitConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/debug")
public class DebugController {

    @Autowired
    private RateLimitConfig rateLimitConfig;

    /**
     * Rate Limit 설정값 확인용 엔드포인트
     */
    @GetMapping("/config")
    public ResponseEntity<Map<String, Object>> getConfig() {
        Map<String, Object> response = new HashMap<>();

        // 티켓 구매 설정
        RateLimitConfig.TicketPurchase ticketConfig = rateLimitConfig.getTicketPurchase();
        Map<String, Object> ticketPurchaseConfig = new HashMap<>();
        ticketPurchaseConfig.put("capacity", ticketConfig.getCapacity());
        ticketPurchaseConfig.put("refillRate", ticketConfig.getRefillRate());
        ticketPurchaseConfig.put("windowSeconds", ticketConfig.getWindowSeconds());

        // 사용자 요청 설정
        RateLimitConfig.UserRequest userConfig = rateLimitConfig.getUserRequest();
        Map<String, Object> userRequestConfig = new HashMap<>();
        userRequestConfig.put("capacity", userConfig.getCapacity());
        userRequestConfig.put("refillRate", userConfig.getRefillRate());
        userRequestConfig.put("windowSeconds", userConfig.getWindowSeconds());

        response.put("ticketPurchase", ticketPurchaseConfig);
        response.put("userRequest", userRequestConfig);
        response.put("configLoaded", ticketConfig != null && userConfig != null);

        return ResponseEntity.ok(response);
    }
}
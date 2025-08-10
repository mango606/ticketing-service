package com.example.ticketing.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class HealthController {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> response = new HashMap<>();

        try {
            // Redis 연결 확인
            redisTemplate.opsForValue().set("health_check", "ok");
            String redisStatus = (String) redisTemplate.opsForValue().get("health_check");

            response.put("status", "UP");
            response.put("redis", "ok".equals(redisStatus) ? "UP" : "DOWN");
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("status", "DOWN");
            response.put("redis", "DOWN");
            response.put("error", e.getMessage());
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.status(503).body(response);
        }
    }

    @GetMapping("/info")
    public ResponseEntity<Map<String, Object>> info() {
        Map<String, Object> response = new HashMap<>();
        response.put("service", "Ticketing Service");
        response.put("version", "1.0.0");
        response.put("rateLimiter", "Token Bucket Algorithm");
        response.put("description", "High-performance ticketing service with rate limiting");

        return ResponseEntity.ok(response);
    }
}
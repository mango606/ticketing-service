package com.example.ticketing.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties
@ConfigurationProperties(prefix = "rate-limiter")
public class RateLimitConfig {

    // application.yml의 각 규칙을 직접 필드로 매핑
    private TicketPurchase ticketPurchase = new TicketPurchase();
    private UserRequest userRequest = new UserRequest();

    public TicketPurchase getTicketPurchase() {
        return ticketPurchase;
    }

    public void setTicketPurchase(TicketPurchase ticketPurchase) {
        this.ticketPurchase = ticketPurchase;
    }

    public UserRequest getUserRequest() {
        return userRequest;
    }

    public void setUserRequest(UserRequest userRequest) {
        this.userRequest = userRequest;
    }

    // 공통 Rate Limit 규칙
    public static class RateLimitRule {
        private int capacity = 10;      // 기본값 설정
        private int refillRate = 2;     // 기본값 설정
        private int windowSeconds = 60; // 기본값 설정

        public int getCapacity() { return capacity; }
        public void setCapacity(int capacity) { this.capacity = capacity; }

        public int getRefillRate() { return refillRate; }
        public void setRefillRate(int refillRate) { this.refillRate = refillRate; }

        public int getWindowSeconds() { return windowSeconds; }
        public void setWindowSeconds(int windowSeconds) { this.windowSeconds = windowSeconds; }

        @Override
        public String toString() {
            return String.format("RateLimitRule{capacity=%d, refillRate=%d, windowSeconds=%d}",
                    capacity, refillRate, windowSeconds);
        }
    }

    // 티켓 구매 규칙
    public static class TicketPurchase extends RateLimitRule {
        public TicketPurchase() {
            super();
            setCapacity(10);
            setRefillRate(2);
            setWindowSeconds(60);
        }
    }

    // 일반 사용자 요청 규칙
    public static class UserRequest extends RateLimitRule {
        public UserRequest() {
            super();
            setCapacity(50);
            setRefillRate(10);
            setWindowSeconds(60);
        }
    }
}
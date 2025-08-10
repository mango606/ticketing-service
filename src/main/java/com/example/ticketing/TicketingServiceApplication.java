package com.example.ticketing;

import com.example.ticketing.config.RateLimitConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(RateLimitConfig.class)
public class TicketingServiceApplication {
	public static void main(String[] args) {
		SpringApplication.run(TicketingServiceApplication.class, args);
	}
}
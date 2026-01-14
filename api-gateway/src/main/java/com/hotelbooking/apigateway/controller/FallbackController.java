package com.hotelbooking.apigateway.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/fallback")
@Slf4j
public class FallbackController {

    @GetMapping("/booking")
    public ResponseEntity<Map<String, Object>> bookingServiceFallback() {
        log.warn("Booking Service is unavailable, returning fallback response");

        Map<String, Object> response = new HashMap<>();
        response.put("timestamp", LocalDateTime.now());
        response.put("status", HttpStatus.SERVICE_UNAVAILABLE.value());
        response.put("error", "Service Unavailable");
        response.put("message", "Booking Service is temporarily unavailable. Please try again later.");
        response.put("service", "booking-service");

        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response);
    }

    @GetMapping("/hotel")
    public ResponseEntity<Map<String, Object>> hotelServiceFallback() {
        log.warn("Hotel Service is unavailable, returning fallback response");

        Map<String, Object> response = new HashMap<>();
        response.put("timestamp", LocalDateTime.now());
        response.put("status", HttpStatus.SERVICE_UNAVAILABLE.value());
        response.put("error", "Service Unavailable");
        response.put("message", "Hotel Service is temporarily unavailable. Please try again later.");
        response.put("service", "hotel-service");

        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(response);
    }

    @GetMapping("/gateway")
    public ResponseEntity<Map<String, Object>> gatewayFallback() {
        log.warn("API Gateway fallback endpoint called");

        Map<String, Object> response = new HashMap<>();
        response.put("timestamp", LocalDateTime.now());
        response.put("status", HttpStatus.OK.value());
        response.put("message", "API Gateway is running");
        response.put("services", new String[]{"booking-service", "hotel-service", "eureka-server"});

        return ResponseEntity.ok(response);
    }
}

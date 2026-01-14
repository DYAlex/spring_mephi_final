package com.hotelbooking.apigateway.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class GatewayConfig {

    private final ObjectMapper objectMapper;

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                // Маршрут для Booking Service (публичные эндпоинты)
                .route("booking-service-public", r -> r
                        .path("/api/bookings/user/register", "/api/bookings/user/auth")
                        .uri("lb://BOOKING-SERVICE"))

                // Маршрут для Booking Service (защищенные эндпоинты)
                .route("booking-service", r -> r
                        .path("/api/bookings/**")
                        .filters(f -> f
                                .circuitBreaker(config -> config
                                        .setName("bookingServiceCircuitBreaker")
                                        .setFallbackUri("forward:/fallback/booking")))
                        .uri("lb://BOOKING-SERVICE"))

                // Маршрут для Hotel Service
                .route("hotel-service", r -> r
                        .path("/api/hotels/**", "/api/rooms/**")
                        .filters(f -> f
                                .circuitBreaker(config -> config
                                        .setName("hotelServiceCircuitBreaker")
                                        .setFallbackUri("forward:/fallback/hotel")))
                        .uri("lb://HOTEL-SERVICE"))

                .build();
    }

    @Bean
    public RouteLocator fallbackRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("fallback-booking", r -> r
                        .path("/fallback/booking")
                        .filters(f -> f
                                .setStatus(HttpStatus.SERVICE_UNAVAILABLE)
                                .addResponseHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                                .modifyResponseBody(String.class, String.class,
                                        (exchange, originalBody) -> {
                                            Map<String, Object> response = new HashMap<>();
                                            response.put("timestamp", LocalDateTime.now().toString());
                                            response.put("status", HttpStatus.SERVICE_UNAVAILABLE.value());
                                            response.put("error", "Service Unavailable");
                                            response.put("message", "Booking Service is temporarily unavailable");
                                            response.put("path", exchange.getRequest().getPath().value());

                                            try {
                                                String jsonResponse = objectMapper.writeValueAsString(response);
                                                return Mono.just(jsonResponse);
                                            } catch (Exception e) {
                                                log.error("Error creating fallback response", e);
                                                return Mono.just("{\"error\":\"Internal server error\"}");
                                            }
                                        }))
                        .uri("no://op"))

                .route("fallback-hotel", r -> r
                        .path("/fallback/hotel")
                        .filters(f -> f
                                .setStatus(HttpStatus.SERVICE_UNAVAILABLE)
                                .addResponseHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                                .modifyResponseBody(String.class, String.class,
                                        (exchange, originalBody) -> {
                                            Map<String, Object> response = new HashMap<>();
                                            response.put("timestamp", LocalDateTime.now().toString());
                                            response.put("status", HttpStatus.SERVICE_UNAVAILABLE.value());
                                            response.put("error", "Service Unavailable");
                                            response.put("message", "Hotel Service is temporarily unavailable");
                                            response.put("path", exchange.getRequest().getPath().value());

                                            try {
                                                String jsonResponse = objectMapper.writeValueAsString(response);
                                                return Mono.just(jsonResponse);
                                            } catch (Exception e) {
                                                log.error("Error creating fallback response", e);
                                                return Mono.just("{\"error\":\"Internal server error\"}");
                                            }
                                        }))
                        .uri("no://op"))

                .build();
    }
}

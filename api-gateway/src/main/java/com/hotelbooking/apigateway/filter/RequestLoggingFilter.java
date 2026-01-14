package com.hotelbooking.apigateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Component
@Slf4j
public class RequestLoggingFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String traceId = UUID.randomUUID().toString();

        // Устанавливаем traceId в MDC для логов
        MDC.put("traceId", traceId);

        // Добавляем traceId в заголовки запроса
        ServerWebExchange mutatedExchange = exchange.mutate()
                .request(exchange.getRequest().mutate()
                        .header("X-Trace-ID", traceId)
                        .build())
                .build();

        long startTime = System.currentTimeMillis();
        String method = mutatedExchange.getRequest().getMethod().name();
        String path = mutatedExchange.getRequest().getPath().value();
        String remoteAddress = mutatedExchange.getRequest().getRemoteAddress() != null ?
                mutatedExchange.getRequest().getRemoteAddress().getAddress().toString() : "unknown";

        log.info("Incoming request: [{}] {} from {} (Trace-ID: {})",
                method, path, remoteAddress, traceId);

        return chain.filter(mutatedExchange)
                .doOnSuccess(aVoid -> {
                    long duration = System.currentTimeMillis() - startTime;
                    int statusCode = mutatedExchange.getResponse().getStatusCode() != null ?
                            mutatedExchange.getResponse().getStatusCode().value() : 0;

                    log.info("Request completed: [{}] {} - Status: {} - Duration: {}ms - Trace-ID: {}",
                            method, path, statusCode, duration, traceId);

                    MDC.clear();
                })
                .doOnError(throwable -> {
                    long duration = System.currentTimeMillis() - startTime;
                    int statusCode = mutatedExchange.getResponse().getStatusCode() != null ?
                            mutatedExchange.getResponse().getStatusCode().value() : 0;

                    log.error("Request failed: [{}] {} - Status: {} - Duration: {}ms - Trace-ID: {} - Error: {}",
                            method, path, statusCode, duration, traceId, throwable.getMessage());

                    MDC.clear();
                });
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}

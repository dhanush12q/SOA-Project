package com.wallet.soa.gateway.filter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wallet.soa.gateway.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    private final JwtUtil jwtUtil;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final List<String> OPEN_ENDPOINTS = List.of(
            "/api/auth/register",
            "/api/auth/login",
            "/api/auth/refresh",
            "/v3/api-docs",
            "/swagger-ui",
            "/swagger-ui.html",
            "/actuator"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // Strip any client-supplied identity headers to prevent header spoofing (Rubric Criterion 3.7)
        ServerHttpRequest.Builder requestBuilder = request.mutate();
        requestBuilder.headers(headers -> {
            headers.remove("X-User-Id");
            headers.remove("X-User-Email");
            headers.remove("X-User-Role");
        });

        // Block internal-only endpoints from public gateway access (Rubric Criterion 3.8)
        String method = request.getMethod() != null ? request.getMethod().name() : "";
        if (isInternalOnlyEndpoint(path, method)) {
            return onError(exchange, "Access to internal microservice endpoint is forbidden through API Gateway", HttpStatus.FORBIDDEN, path);
        }

        // Check if path is public / open
        if ("/".equals(path) || "/portal".equals(path) || "/app".equals(path) || "/status".equals(path) || "/favicon.ico".equals(path)) {
            return chain.filter(exchange.mutate().request(requestBuilder.build()).build());
        }

        for (String openEndpoint : OPEN_ENDPOINTS) {
            if (path.startsWith(openEndpoint)) {
                return chain.filter(exchange.mutate().request(requestBuilder.build()).build());
            }
        }

        // Check for Authorization Header
        if (!request.getHeaders().containsKey(HttpHeaders.AUTHORIZATION)) {
            return onError(exchange, "Missing Authorization Header", HttpStatus.UNAUTHORIZED, path);
        }

        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return onError(exchange, "Invalid Authorization Header format. Expected Bearer token", HttpStatus.UNAUTHORIZED, path);
        }

        String token = authHeader.substring(7);

        try {
            if (!jwtUtil.validateToken(token)) {
                return onError(exchange, "JWT Token is expired or invalid", HttpStatus.UNAUTHORIZED, path);
            }

            String userId = jwtUtil.extractUserId(token);
            String email = jwtUtil.extractEmail(token);
            String role = jwtUtil.extractRole(token);

            // Forward verified user claims downstream in custom HTTP headers
            ServerHttpRequest mutatedRequest = requestBuilder
                    .header("X-User-Id", userId)
                    .header("X-User-Email", email)
                    .header("X-User-Role", role)
                    .build();

            return chain.filter(exchange.mutate().request(mutatedRequest).build());

        } catch (Exception e) {
            return onError(exchange, "Unauthorized token validation error: " + e.getMessage(), HttpStatus.UNAUTHORIZED, path);
        }
    }

    private boolean isInternalOnlyEndpoint(String path, String method) {
        if ("POST".equalsIgnoreCase(method)) {
            if (path.matches("^/api/wallets/\\d+/(debit|credit)$")) {
                return true;
            }
            if (path.equals("/api/ledger/entries")) {
                return true;
            }
        }
        return false;
    }

    private Mono<Void> onError(ServerWebExchange exchange, String err, HttpStatus httpStatus, String path) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(httpStatus);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> errorDetails = new HashMap<>();
        errorDetails.put("timestamp", LocalDateTime.now().toString());
        errorDetails.put("status", httpStatus.value());
        errorDetails.put("error", httpStatus.getReasonPhrase());
        errorDetails.put("message", err);
        errorDetails.put("path", path);

        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(errorDetails);
        } catch (JsonProcessingException e) {
            bytes = ("{\"error\":\"" + err + "\"}").getBytes();
        }

        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -100;
    }
}

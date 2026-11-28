package com.wallet.soa.gateway;

import com.wallet.soa.gateway.filter.JwtAuthenticationFilter;
import com.wallet.soa.gateway.util.JwtUtil;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Tag("security")
@Tag("gateway")
class ApiGatewaySecurityFilterTests {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private JwtAuthenticationFilter filter;

    private static final String SECRET = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";
    private SecretKey key;

    @BeforeEach
    void setUp() {
        key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    }

    private String generateTestToken(String subject, Long userId, String role, long expirationDeltaMs) {
        return Jwts.builder()
                .subject(subject)
                .claims(Map.of("userId", userId, "role", role))
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + expirationDeltaMs))
                .signWith(key)
                .compact();
    }

    @Test
    void testValidJwtTokenVerification() {
        String token = generateTestToken("alice@example.com", 2L, "ROLE_USER", 3600000);
        assertTrue(jwtUtil.validateToken(token));
        assertEquals("alice@example.com", jwtUtil.extractEmail(token));
        assertEquals("2", jwtUtil.extractUserId(token));
        assertEquals("ROLE_USER", jwtUtil.extractRole(token));
    }

    @Test
    void testExpiredJwtTokenRejection() {
        String expiredToken = generateTestToken("alice@example.com", 2L, "ROLE_USER", -10000);
        assertFalse(jwtUtil.validateToken(expiredToken));
        assertTrue(jwtUtil.isTokenExpired(expiredToken));
    }

    @Test
    void testTamperedSignatureJwtTokenRejection() {
        String token = generateTestToken("alice@example.com", 2L, "ROLE_USER", 3600000);
        String tamperedToken = token.substring(0, token.length() - 5) + "ABCDE";
        assertFalse(jwtUtil.validateToken(tamperedToken));
    }

    @Test
    void testFilterAllowsOpenEndpointsWithoutToken() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/auth/login").build();
        ServerWebExchange exchange = MockServerWebExchange.from(request);

        AtomicBoolean executedChain = new AtomicBoolean(false);
        GatewayFilterChain chain = ex -> {
            executedChain.set(true);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();
        assertTrue(executedChain.get(), "Open endpoint /api/auth/login should bypass filter without token");
    }

    @Test
    void testFilterRejectsProtectedEndpointWithoutTokenWith401() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/wallets/my").build();
        ServerWebExchange exchange = MockServerWebExchange.from(request);

        GatewayFilterChain chain = ex -> Mono.empty();

        filter.filter(exchange, chain).block();
        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void testFilterRejectsTamperedTokenWith401() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/wallets/my")
                .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.tampered.token")
                .build();
        ServerWebExchange exchange = MockServerWebExchange.from(request);

        GatewayFilterChain chain = ex -> Mono.empty();

        filter.filter(exchange, chain).block();
        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void testFilterBlocksInternalEndpointsFromPublicAccessWith403() {
        String token = generateTestToken("alice@example.com", 2L, "ROLE_USER", 3600000);

        // Client attempts to call internal debit endpoint through API Gateway
        MockServerHttpRequest debitReq = MockServerHttpRequest.method(HttpMethod.POST, "/api/wallets/2/debit")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .build();
        ServerWebExchange debitExchange = MockServerWebExchange.from(debitReq);

        filter.filter(debitExchange, ex -> Mono.empty()).block();
        assertEquals(HttpStatus.FORBIDDEN, debitExchange.getResponse().getStatusCode(),
                "Internal debit endpoint must be blocked from public gateway access with 403 Forbidden");

        // Client attempts to call internal ledger entry creation through API Gateway
        MockServerHttpRequest ledgerReq = MockServerHttpRequest.method(HttpMethod.POST, "/api/ledger/entries")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .build();
        ServerWebExchange ledgerExchange = MockServerWebExchange.from(ledgerReq);

        filter.filter(ledgerExchange, ex -> Mono.empty()).block();
        assertEquals(HttpStatus.FORBIDDEN, ledgerExchange.getResponse().getStatusCode(),
                "Internal ledger entry creation endpoint must be blocked with 403 Forbidden");
    }

    @Test
    void testFilterStripsClientSuppliedIdentityHeadersToPreventSpoofing() {
        String token = generateTestToken("alice@example.com", 2L, "ROLE_USER", 3600000);

        // Malicious client supplies forged X-User-Id: 1 (Admin) in headers
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/wallets/my")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .header("X-User-Id", "1") // Forged header!
                .header("X-User-Role", "ROLE_ADMIN") // Forged role!
                .build();
        ServerWebExchange exchange = MockServerWebExchange.from(request);

        AtomicBoolean downstreamVerified = new AtomicBoolean(false);
        GatewayFilterChain chain = ex -> {
            // Verify downstream request headers are overwritten by verified JWT claims!
            String downstreamUserId = ex.getRequest().getHeaders().getFirst("X-User-Id");
            String downstreamRole = ex.getRequest().getHeaders().getFirst("X-User-Role");

            assertEquals("2", downstreamUserId, "Downstream X-User-Id must be from token (2), NOT spoofed value (1)");
            assertEquals("ROLE_USER", downstreamRole, "Downstream X-User-Role must be from token (ROLE_USER)");
            downstreamVerified.set(true);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();
        assertTrue(downstreamVerified.get());
    }
}

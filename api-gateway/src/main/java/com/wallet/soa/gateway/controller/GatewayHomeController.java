package com.wallet.soa.gateway.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class GatewayHomeController {

    @Value("${FRONTEND_URL:http://localhost:5173}")
    private String frontendUrl;

    @Value("${EUREKA_SERVER_URL:http://localhost:8761}")
    private String eurekaUrl;

    @Value("${AUTH_SERVICE_URL:http://localhost:8081}")
    private String authServiceUrl;

    @Value("${USER_SERVICE_URL:http://localhost:8082}")
    private String userServiceUrl;

    @Value("${WALLET_SERVICE_URL:http://localhost:8083}")
    private String walletServiceUrl;

    @Value("${TRANSACTION_SERVICE_URL:http://localhost:8084}")
    private String transactionServiceUrl;

    @Value("${LEDGER_SERVICE_URL:http://localhost:8085}")
    private String ledgerServiceUrl;

    @Value("${NOTIFICATION_SERVICE_URL:http://localhost:8086}")
    private String notificationServiceUrl;

    private String getFrontendLoginUrl() {
        String base = frontendUrl != null ? frontendUrl.replaceAll("/+$", "") : "http://localhost:5173";
        return base + "/login";
    }

    private String cleanEurekaUrl() {
        if (eurekaUrl == null) return "http://localhost:8761";
        return eurekaUrl.replace("/eureka/", "").replace("/eureka", "");
    }

    /**
     * Root endpoint on API Gateway (Port 8080)
     * - If Accept header is JSON, returns system status overview.
     * - If ?direct=true is passed, issues an immediate HTTP 302 redirect to React Login.
     * - Otherwise renders the Gateway Services Portal.
     */
    @GetMapping(value = "/")
    public Mono<ResponseEntity<?>> home(
            @RequestParam(value = "direct", defaultValue = "false") boolean direct,
            ServerWebExchange exchange
    ) {
        String accept = exchange.getRequest().getHeaders().getFirst("Accept");
        if (accept != null && accept.contains(MediaType.APPLICATION_JSON_VALUE)) {
            return Mono.just(ResponseEntity.ok(buildStatusMap()));
        }

        if (direct) {
            return Mono.just(ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(getFrontendLoginUrl()))
                    .build());
        }

        return Mono.just(ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(buildPortalHtml(false)));
    }

    /**
     * Dedicated Portal endpoint at /portal
     */
    @GetMapping(value = "/portal", produces = MediaType.TEXT_HTML_VALUE)
    public Mono<String> portal() {
        return Mono.just(buildPortalHtml(false));
    }

    /**
     * Direct 302 redirect to Frontend Login at /app or /login
     */
    @GetMapping(value = {"/app", "/login"})
    public Mono<ResponseEntity<Void>> app() {
        return Mono.just(ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(getFrontendLoginUrl()))
                .build());
    }

    /**
     * System status JSON endpoint at /status
     */
    @GetMapping(value = "/status", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<Map<String, Object>> status() {
        return Mono.just(buildStatusMap());
    }

    private Map<String, Object> buildStatusMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("system", "Fault-Tolerant Digital Wallet & Real-Time Financial Ledger System");
        map.put("gateway", "Spring Cloud Gateway");
        map.put("gatewayPort", 8080);
        map.put("status", "UP");
        map.put("frontendUrl", getFrontendLoginUrl());
        map.put("eurekaUrl", cleanEurekaUrl());

        Map<String, String> swaggerDocs = new LinkedHashMap<>();
        swaggerDocs.put("authService", authServiceUrl + "/swagger-ui.html");
        swaggerDocs.put("userService", userServiceUrl + "/swagger-ui.html");
        swaggerDocs.put("walletService", walletServiceUrl + "/swagger-ui.html");
        swaggerDocs.put("transactionService", transactionServiceUrl + "/swagger-ui.html");
        swaggerDocs.put("ledgerService", ledgerServiceUrl + "/swagger-ui.html");
        swaggerDocs.put("notificationService", notificationServiceUrl + "/swagger-ui.html");
        map.put("swaggerDocumentation", swaggerDocs);

        Map<String, String> actuator = new LinkedHashMap<>();
        actuator.put("health", "/actuator/health");
        actuator.put("routes", "/actuator/gateway/routes");
        map.put("actuatorEndpoints", actuator);

        return map;
    }

    private String buildPortalHtml(boolean autoRedirect) {
        String targetLoginUrl = getFrontendLoginUrl();
        String displayEurekaUrl = cleanEurekaUrl();

        return "<!DOCTYPE html>\n" +
                "<html lang=\"en\">\n" +
                "<head>\n" +
                "  <meta charset=\"UTF-8\">\n" +
                "  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n" +
                "  <title>FinLedger — API Gateway & Services Portal</title>\n" +
                "  <style>\n" +
                "    :root {\n" +
                "      --bg: #0b0f19;\n" +
                "      --card-bg: #151c2c;\n" +
                "      --card-border: #232d42;\n" +
                "      --primary: #3b82f6;\n" +
                "      --accent: #10b981;\n" +
                "      --text: #f3f4f6;\n" +
                "      --text-muted: #9ca3af;\n" +
                "    }\n" +
                "    * { box-sizing: border-box; margin: 0; padding: 0; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; }\n" +
                "    body { background: var(--bg); color: var(--text); padding: 24px; min-height: 100vh; }\n" +
                "    .container { max-width: 1000px; margin: 0 auto; }\n" +
                "    header { text-align: center; margin-bottom: 30px; padding: 20px 0; border-bottom: 1px solid var(--card-border); }\n" +
                "    .badge { display: inline-block; padding: 6px 14px; background: rgba(59, 130, 246, 0.15); color: var(--primary); border: 1px solid rgba(59,130,246,0.3); border-radius: 9999px; font-size: 13px; font-weight: 600; margin-bottom: 12px; }\n" +
                "    h1 { font-size: 26px; font-weight: 700; color: #fff; margin-bottom: 8px; }\n" +
                "    .subtitle { color: var(--text-muted); font-size: 14px; }\n" +
                "    .action-btn { display: inline-block; padding: 10px 20px; background: var(--primary); color: white; text-decoration: none; border-radius: 8px; font-weight: 600; font-size: 14px; transition: background 0.2s; }\n" +
                "    .action-btn:hover { background: #2563eb; }\n" +
                "    .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(300px, 1fr)); gap: 18px; margin-bottom: 30px; }\n" +
                "    .card { background: var(--card-bg); border: 1px solid var(--card-border); border-radius: 12px; padding: 20px; transition: transform 0.2s, border-color 0.2s; }\n" +
                "    .card:hover { transform: translateY(-2px); border-color: var(--primary); }\n" +
                "    .card-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 10px; }\n" +
                "    .card-title { font-size: 17px; font-weight: 600; color: #fff; display: flex; align-items: center; gap: 8px; }\n" +
                "    .port-tag { background: #1f2937; padding: 3px 8px; border-radius: 4px; font-size: 12px; font-family: monospace; color: #60a5fa; }\n" +
                "    .card p { color: var(--text-muted); font-size: 13px; margin-bottom: 14px; line-height: 1.4; }\n" +
                "    .card-link { display: inline-flex; align-items: center; gap: 6px; color: var(--primary); text-decoration: none; font-size: 14px; font-weight: 500; }\n" +
                "    .card-link:hover { text-decoration: underline; color: #60a5fa; }\n" +
                "    .creds-card { background: var(--card-bg); border: 1px solid var(--card-border); border-radius: 12px; padding: 20px; margin-bottom: 24px; }\n" +
                "    .creds-card h3 { font-size: 16px; margin-bottom: 12px; color: #fff; }\n" +
                "    .creds-table { width: 100%; border-collapse: collapse; font-size: 13px; }\n" +
                "    .creds-table th, .creds-table td { padding: 8px 12px; text-align: left; border-bottom: 1px solid #1f2937; }\n" +
                "    .creds-table th { color: var(--text-muted); font-weight: 500; }\n" +
                "    .creds-table code { background: #1f2937; padding: 2px 6px; border-radius: 4px; font-family: monospace; color: #34d399; }\n" +
                "    footer { text-align: center; color: var(--text-muted); font-size: 13px; padding-top: 20px; border-top: 1px solid var(--card-border); }\n" +
                "  </style>\n" +
                "</head>\n" +
                "<body>\n" +
                "  <div class=\"container\">\n" +
                "    <header>\n" +
                "      <span class=\"badge\">API GATEWAY ACTIVE</span>\n" +
                "      <h1>Fault-Tolerant Digital Wallet & Real-Time Financial Ledger</h1>\n" +
                "      <p class=\"subtitle\">Service-Oriented Architecture (SOA) Microservices Platform</p>\n" +
                "    </header>\n" +
                "    <div class=\"grid\">\n" +
                "      <div class=\"card\" style=\"border-color: #3b82f6; background: rgba(59,130,246,0.06);\">\n" +
                "        <div class=\"card-header\">\n" +
                "          <span class=\"card-title\">🌐 Web Frontend (React Application)</span>\n" +
                "          <span class=\"port-tag\">PORT 5173</span>\n" +
                "        </div>\n" +
                "        <p>Interactive single-page digital wallet application with live balance updates, money transfers, and transaction ledger.</p>\n" +
                "        <a href=\"" + targetLoginUrl + "\" class=\"action-btn\" style=\"display: inline-block;\">Open Login Page &rarr;</a>\n" +
                "      </div>\n" +
                "      <div class=\"card\">\n" +
                "        <div class=\"card-header\">\n" +
                "          <span class=\"card-title\">🧭 Service Registry (Eureka)</span>\n" +
                "          <span class=\"port-tag\">PORT 8761</span>\n" +
                "        </div>\n" +
                "        <p>Spring Cloud Netflix Eureka dashboard tracking heartbeats, service instances, and cluster health in real time.</p>\n" +
                "        <a href=\"" + displayEurekaUrl + "\" target=\"_blank\" class=\"card-link\">Open Eureka Dashboard &rarr;</a>\n" +
                "      </div>\n" +
                "      <div class=\"card\">\n" +
                "        <div class=\"card-header\">\n" +
                "          <span class=\"card-title\">🛡️ Auth Service (Swagger)</span>\n" +
                "          <span class=\"port-tag\">PORT 8081</span>\n" +
                "        </div>\n" +
                "        <p>JWT authentication, token issuance, refresh lifecycle, and user registration endpoints.</p>\n" +
                "        <a href=\"" + authServiceUrl + "/swagger-ui.html\" target=\"_blank\" class=\"card-link\">Open Auth Swagger &rarr;</a>\n" +
                "      </div>\n" +
                "      <div class=\"card\">\n" +
                "        <div class=\"card-header\">\n" +
                "          <span class=\"card-title\">👤 User Service (Swagger)</span>\n" +
                "          <span class=\"port-tag\">PORT 8082</span>\n" +
                "        </div>\n" +
                "        <p>User KYC verification, customer profiles, and personal identity records management.</p>\n" +
                "        <a href=\"" + userServiceUrl + "/swagger-ui.html\" target=\"_blank\" class=\"card-link\">Open User Swagger &rarr;</a>\n" +
                "      </div>\n" +
                "      <div class=\"card\">\n" +
                "        <div class=\"card-header\">\n" +
                "          <span class=\"card-title\">💳 Wallet Service (Swagger)</span>\n" +
                "          <span class=\"port-tag\">PORT 8083</span>\n" +
                "        </div>\n" +
                "        <p>Pessimistic-locked balance checks, atomic debit/credit operations, and wallet lifecycle management.</p>\n" +
                "        <a href=\"" + walletServiceUrl + "/swagger-ui.html\" target=\"_blank\" class=\"card-link\">Open Wallet Swagger &rarr;</a>\n" +
                "      </div>\n" +
                "      <div class=\"card\">\n" +
                "        <div class=\"card-header\">\n" +
                "          <span class=\"card-title\">⚡ Transaction Service (Swagger)</span>\n" +
                "          <span class=\"port-tag\">PORT 8084</span>\n" +
                "        </div>\n" +
                "        <p>Distributed fund transfer orchestration with Resilience4j Circuit Breaker, Retry, and idempotency safeguards.</p>\n" +
                "        <a href=\"" + transactionServiceUrl + "/swagger-ui.html\" target=\"_blank\" class=\"card-link\">Open Transaction Swagger &rarr;</a>\n" +
                "      </div>\n" +
                "      <div class=\"card\">\n" +
                "        <div class=\"card-header\">\n" +
                "          <span class=\"card-title\">📑 Ledger Service (Swagger)</span>\n" +
                "          <span class=\"port-tag\">PORT 8085</span>\n" +
                "        </div>\n" +
                "        <p>Double-entry bookkeeping journal entries, audit trail invariants (Debit = Credit), and immutability rules.</p>\n" +
                "        <a href=\"" + ledgerServiceUrl + "/swagger-ui.html\" target=\"_blank\" class=\"card-link\">Open Ledger Swagger &rarr;</a>\n" +
                "      </div>\n" +
                "      <div class=\"card\">\n" +
                "        <div class=\"card-header\">\n" +
                "          <span class=\"card-title\">🔔 Notification Service (Swagger)</span>\n" +
                "          <span class=\"port-tag\">PORT 8086</span>\n" +
                "        </div>\n" +
                "        <p>Real-time event logging, audit alerts, and customer transaction notifications.</p>\n" +
                "        <a href=\"" + notificationServiceUrl + "/swagger-ui.html\" target=\"_blank\" class=\"card-link\">Open Notification Swagger &rarr;</a>\n" +
                "      </div>\n" +
                "      <div class=\"card\">\n" +
                "        <div class=\"card-header\">\n" +
                "          <span class=\"card-title\">🚦 Gateway Actuator & Routes</span>\n" +
                "          <span class=\"port-tag\">PORT 8080</span>\n" +
                "        </div>\n" +
                "        <p>Spring Cloud Gateway live route locator metrics, filter definitions, and health probes.</p>\n" +
                "        <a href=\"/actuator/gateway/routes\" target=\"_blank\" class=\"card-link\">View Live Gateway Routes &rarr;</a>\n" +
                "      </div>\n" +
                "    </div>\n" +
                "\n" +
                "    <div class=\"creds-card\">\n" +
                "      <h3>🔑 Quick Demo Login Credentials</h3>\n" +
                "      <table class=\"creds-table\">\n" +
                "        <thead>\n" +
                "          <tr><th>Role</th><th>Name</th><th>Email</th><th>Password</th><th>Initial Balance</th></tr>\n" +
                "        </thead>\n" +
                "        <tbody>\n" +
                "          <tr><td>Admin</td><td>System Admin</td><td><code>admin@example.com</code></td><td><code>Admin@123</code></td><td>₹50,000.00</td></tr>\n" +
                "          <tr><td>User</td><td>Dhanush</td><td><code>dhanush@example.com</code></td><td><code>Dhanush@123</code></td><td>₹15,000.00</td></tr>\n" +
                "          <tr><td>User</td><td>Alice Sharma</td><td><code>alice@example.com</code></td><td><code>Alice@123</code></td><td>₹10,000.00</td></tr>\n" +
                "          <tr><td>User</td><td>Bob Verma</td><td><code>bob@example.com</code></td><td><code>Bob@123</code></td><td>₹5,000.00</td></tr>\n" +
                "        </tbody>\n" +
                "      </table>\n" +
                "    </div>\n" +
                "\n" +
                "    <footer>\n" +
                "      FinLedger Distributed Architecture &bull; Spring Boot 3 &bull; Spring Cloud 2023 &bull; React 18\n" +
                "    </footer>\n" +
                "  </div>\n" +
                "</body>\n" +
                "</html>";
    }
}

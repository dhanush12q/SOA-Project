# 15-Slide Presentation Content
# Fault-Tolerant Digital Wallet & Real-Time Financial Ledger System

---

## SLIDE 1 — Title Slide

**Title:** Fault-Tolerant Digital Wallet & Real-Time Financial Ledger System

**Sub-title:** A Cloud-Native SOA Microservices Architecture

**Subject:** SOA Programming and Microservices

**Team:** [Your Name / Team Name]

**Institution:** [Your College/University Name]

**Technology Stack:** Java 21 | Spring Boot 3.3.4 | Spring Cloud 2023.0.3 | PostgreSQL | JWT | Resilience4j

---

## SLIDE 2 — Problem Statement

### "Traditional Financial Systems Are Brittle"

**Challenges in Monolithic Financial Applications:**

| Problem | Impact |
|---------|--------|
| Single point of failure | One bug crashes entire system |
| Cannot scale components independently | Server costs escalate |
| Data consistency nightmares | Ledger can go unbalanced |
| Deployment coupling | All features released together |
| No fault isolation | Cascading failures system-wide |

**Real-World Impact:**
- Bank payment gateways go down during peak hours
- Duplicate transactions from network retries
- Lost transactions when ledger service is unavailable
- Unauthorized transactions from weak security

---

## SLIDE 3 — Existing System (Monolithic Approach)

```
┌─────────────────────────────────────────┐
│             MONOLITHIC APP              │
│                                         │
│  Auth + Wallet + Ledger + Notification  │
│           (All in One)                  │
│                                         │
│              Single DB                  │
└─────────────────────────────────────────┘
```

**Problems:**
- ❌ Single database for all operations → Bottleneck
- ❌ All modules must restart for any single change
- ❌ No independent scaling of wallet or ledger
- ❌ Ledger records can be accidentally modified
- ❌ No retry mechanism if ledger write fails
- ❌ Duplicate transactions on network retry

---

## SLIDE 4 — Proposed System

### "Distributed Microservices Architecture"

```
Client → API Gateway → [Auth | User | Wallet | Transaction | Ledger | Notification]
                              ↓
                    Eureka Service Discovery
                    Each service: own DB, own lifecycle, own scaling
```

**Benefits:**
- ✅ Each service scales independently
- ✅ Failure isolated to one service
- ✅ Circuit breaker prevents cascading failures
- ✅ Idempotency prevents duplicate transactions
- ✅ Immutable ledger guarantees audit integrity
- ✅ JWT security with role-based access control

---

## SLIDE 5 — Objectives

1. **Implement** 8 microservices with Spring Boot 3.3.4 + Spring Cloud
2. **Build** a double-entry financial ledger with mathematical invariant enforcement
3. **Ensure** idempotency for money transfers (no double deductions)
4. **Apply** Resilience4j circuit breakers for fault tolerance
5. **Secure** all APIs with JWT + BCrypt password hashing
6. **Enable** dynamic service discovery with Eureka Server
7. **Route** all traffic through API Gateway with JWT validation
8. **Log** every financial event in an immutable audit trail

---

## SLIDE 6 — Technical Requirements

### Functional Requirements
- User registration, login, and profile management
- Wallet creation, deposit, withdrawal
- Peer-to-peer money transfer (P2P)
- Real-time double-entry ledger bookkeeping
- Financial event notifications
- Admin dashboard for audit and oversight

### Non-Functional Requirements
| Requirement | Implementation |
|-------------|---------------|
| Fault Tolerance | Resilience4j Circuit Breaker + Retry |
| Financial Safety | BigDecimal arithmetic, pessimistic locking |
| Idempotency | Idempotency-Key header + DB cache |
| Security | JWT HS256, BCrypt(12), role-based auth |
| Observability | Spring Actuator, Swagger UI per service |
| Scalability | Independent horizontal scaling per service |

---

## SLIDE 7 — Microservices Architecture

```
                     ┌─────────────────┐
                     │ Eureka Registry │ :8761
                     └────────┬────────┘
                              │
                     ┌────────▼────────┐
           ─────────▶│   API Gateway   │ :8080
                     │ JWT Filter      │
                     │ Load Balancer   │
                     └────────┬────────┘
         ┌───────────┬────────┴──────────┬──────────┐
         ▼           ▼                   ▼          ▼
  ┌────────────┐ ┌──────────┐    ┌─────────────┐ ┌──────────┐
  │    Auth    │ │   User   │    │   Wallet    │ │  Ledger  │
  │  Service   │ │ Service  │    │  Service    │ │ Service  │
  │  :8081     │ │  :8082   │    │  :8083      │ │  :8085   │
  └────────────┘ └──────────┘    └─────────────┘ └──────────┘
                                        │
                               ┌────────▼────────┐
                               │   Transaction   │
                               │    Service      │ :8084
                               │ Circuit Breaker │
                               └────────┬────────┘
                                        │
                               ┌────────▼────────┐
                               │  Notification   │
                               │   Service       │ :8086
                               └─────────────────┘
```

---

## SLIDE 8 — Service Discovery (Eureka)

### How It Works:
1. **Service Registry** (Eureka Server) starts at `:8761`
2. Each microservice **registers** on startup with its name and IP
3. API Gateway queries Eureka for service locations
4. **Load balancing** across multiple instances via Spring Cloud LoadBalancer
5. Unhealthy instances automatically removed after 4 seconds

### Benefits:
- No hard-coded IP addresses in configuration
- Services discover each other dynamically
- Supports zero-downtime deployments
- Eureka Dashboard shows real-time service health

**Eureka Dashboard:** http://localhost:8761

---

## SLIDE 9 — JWT Authentication

### Token Flow:
```
1. POST /api/auth/login → { email, password }
                    ↓
2. Auth Service: BCrypt.matches(password, hash)
                    ↓
3. JWT Generated:
   {
     "sub": "alice@example.com",
     "userId": 2,
     "role": "ROLE_USER",
     "iat": 1727001234,
     "exp": 1727087634
   }
                    ↓
4. Client stores token, sends: Authorization: Bearer <token>
                    ↓
5. API Gateway validates JWT signature → Injects X-User-Id, X-User-Role headers
                    ↓
6. Downstream services read headers without re-validating JWT
```

**Security:**
- Passwords: BCrypt with cost factor 12 (never stored plain text)
- JWT: HS256, 24-hour expiry
- Refresh tokens: 7-day validity
- Role-based: `ROLE_USER` vs `ROLE_ADMIN`

---

## SLIDE 10 — API Gateway

### Role: Single Entry Point for All Clients

**Routing Table:**
| Path Pattern | Target Service |
|-------------|---------------|
| `/api/auth/**` | auth-service |
| `/api/users/**` | user-service |
| `/api/wallets/**` | wallet-service |
| `/api/transactions/**` | transaction-service |
| `/api/ledger/**` | ledger-service |
| `/api/notifications/**` | notification-service |

**Gateway Features:**
- JWT authentication filter (blocks unauthenticated requests)
- CORS configuration for cross-origin clients
- Eureka-based dynamic service resolution (`lb://service-name`)
- Consistent error responses (JSON format)
- No hard-coded upstream addresses

---

## SLIDE 11 — Fault Tolerance

### Resilience4j Circuit Breaker Pattern

**States:**
```
CLOSED (normal) → [failure threshold exceeded] → OPEN (blocking)
                                                      ↓ (wait 10s)
                                                  HALF-OPEN (test)
                                                      ↓ (success)
                                                   CLOSED ◄──────
```

**Configuration:**
- Failure threshold: 50% in 10 calls
- Wait in OPEN state: 10 seconds
- Retry: 3 attempts with exponential backoff

**Fallback for Ledger Failure:**
```
Transaction commits successfully → Ledger Service DOWN
                ↓
  Circuit Breaker triggers fallback
                ↓
  Saves to pending_ledger_sync table
                ↓
  Scheduler retries every 15 seconds
                ↓
  On recovery → COMPLETED
```

**Financial Guarantee:** Money is NEVER deducted without eventual ledger recording.

---

## SLIDE 12 — Real-Time Financial Ledger

### Double-Entry Bookkeeping

**The Mathematical Invariant:**
```
For every successful transfer:
  Total DEBIT = Total CREDIT
  (Verified atomically before commit)
```

**Example: Transfer ₹1,000 (Alice → Bob)**

| Entry | Wallet | Type | Amount |
|-------|--------|------|--------|
| 1 | Alice's Wallet (ID: 1) | DEBIT | ₹1,000 |
| 2 | Bob's Wallet (ID: 2) | CREDIT | ₹1,000 |

**Invariant Check:** ₹1,000 = ₹1,000 ✅

**Audit API Response:**
```json
{
  "transactionId": "TXN-ABC123",
  "totalDebit": 1000.00,
  "totalCredit": 1000.00,
  "balanced": true,
  "auditStatus": "VERIFIED_BALANCED"
}
```

**Immutability:** `@PreUpdate` and `@PreRemove` JPA hooks throw exceptions if any modification is attempted on ledger records.

---

## SLIDE 13 — Database Design

### Database-per-Service Principle

Each microservice has its **own isolated database** — no shared tables.

**Key Design Decisions:**
- `BigDecimal(precision=19, scale=4)` for all monetary columns
- UUID-format transaction IDs (`TXN-XXXXXXXX`)
- `@Version` field for optimistic locking fallback
- Pessimistic write locks (`SELECT FOR UPDATE`) during balance mutations
- Immutable ledger entries enforced at JPA lifecycle level
- Indexes on foreign keys, status columns, and idempotency keys

**Entity Relationships (per service):**
```
Auth: User ──< RefreshToken
Wallet: Wallet ──< WalletTransaction
Transaction: Transaction ──< IdempotencyRecord
             Transaction ──< PendingLedgerSync
Ledger: Transaction (string ID) ──< LedgerEntry
```

---

## SLIDE 14 — Results & Demo

### System Verification Results

| Test | Status |
|------|--------|
| User registration + login | ✅ PASS |
| JWT validation at gateway | ✅ PASS |
| Wallet creation + deposit | ✅ PASS |
| Withdrawal (sufficient funds) | ✅ PASS |
| Withdrawal (insufficient funds) | ✅ PASS — 400 error returned |
| Money transfer | ✅ PASS |
| Idempotency deduplication | ✅ PASS — Cached response, no double deduction |
| Ledger Debit = Credit | ✅ PASS |
| Unbalanced ledger rejection | ✅ PASS — 422 error returned |
| Circuit breaker fallback | ✅ PASS — Saved to pending queue |

### Demo Scenario:
```
Alice: ₹10,000 → Transfer ₹1,000 → Bob
Alice: ₹9,000 ✅
Bob:  ₹6,000 ✅
Ledger: DEBIT Alice ₹1,000 = CREDIT Bob ₹1,000 ✅
```

---

## SLIDE 15 — Future Scope

### Phase 2 Roadmap

| Enhancement | Technology |
|-------------|------------|
| Event-driven ledger sync | Apache Kafka |
| Distributed tracing | OpenTelemetry + Jaeger |
| Centralized config | Spring Cloud Config Server |
| Rate limiting | Redis + API Gateway filter |
| Multi-currency support | Currency Conversion Service |
| Payment integration | Razorpay / Stripe API |
| Fraud detection | ML-based anomaly detection |
| Push notifications | Firebase Cloud Messaging |
| CQRS for analytics | EventStore / MongoDB read model |
| CI/CD pipeline | GitHub Actions + Docker Hub |

### DTI (Digital Transformation Insights)
- **Cloud-Native Architecture** eliminates infrastructure lock-in
- **API-Driven Integration** enables ecosystem connectivity
- **Real-Time Processing** replaces batch-mode financial reconciliation
- **Resilience Engineering** ensures 99.9% financial operation reliability
- **Zero-Trust Security** with JWT protects every endpoint

---

*"This system demonstrates how modern cloud-native microservices can deliver the security, resilience, and mathematical consistency required for production-grade financial applications."*

# DTI Concepts — Digital Transformation & Innovation

## Concepts Demonstrated in This Project

---

### 1. Digital Transformation

**Definition:** The integration of digital technology into all areas of a business, fundamentally changing how it operates and delivers value.

**In This Project:**
- Traditional cash-based transactions replaced by a digital wallet ecosystem
- Manual double-entry bookkeeping automated with enforced mathematical invariants
- Real-time balance updates replacing end-of-day batch processing
- SMS/paper receipts replaced by real-time digital notifications

**Implemented:** ✅ (Fully running digital wallet system)

---

### 2. Distributed Systems

**Definition:** A collection of independent computers that appear to the user as a single coherent system.

**In This Project:**
- 8 independent microservices on different JVM processes and ports
- Services communicate via REST over the network
- Eureka provides distributed service registry and discovery
- Partial failures handled gracefully — one service down does not halt the system

**Implemented:** ✅ (All 8 services run independently)

---

### 3. Cloud-Native Architecture

**Definition:** Designing applications to exploit cloud computing advantages: scalability, elasticity, resilience, and observability.

**In This Project:**
- **Containerization:** Docker Compose for full-stack container orchestration
- **Externalized Configuration:** `application.yml` + environment variables
- **Service Discovery:** Eureka-based dynamic registration
- **Health Checks:** Spring Actuator at `/actuator/health`
- **Horizontal Scaling:** Stateless services can have multiple instances

**Implemented:** ✅ (Docker Compose + Actuator + Eureka)  
**Future Enhancement:** Kubernetes + Helm charts

---

### 4. Microservices Architecture

**Definition:** An architectural style structuring an application as a collection of loosely coupled, independently deployable services.

**In This Project:**
- Auth, User, Wallet, Transaction, Ledger, Notification — each a self-contained Spring Boot app
- Database-per-Service pattern (each service has its own H2/PostgreSQL database)
- Independent build, test, and deployment lifecycle per service
- Bounded contexts prevent tight coupling (Wallet service doesn't know about Ledger internals)

**Implemented:** ✅ (8 microservices, each with own pom.xml, application.yml, DB)

---

### 5. API-Driven Architecture

**Definition:** All functionality exposed and consumed via well-defined, versioned APIs.

**In This Project:**
- Every operation accessible via REST API
- OpenAPI 3.0 / Swagger UI documentation for every service
- API Gateway as single entry point for all consumers
- Standardized error response format across all services

**Implemented:** ✅ (Swagger at each service's `/swagger-ui.html`)

---

### 6. Real-Time Processing

**Definition:** Processing data and delivering results immediately as events occur.

**In This Project:**
- Balance updates applied immediately on deposit/withdraw/transfer
- Ledger entries committed within the same transaction (or queued for retry)
- Notifications dispatched immediately after successful transfers
- Scheduler retries ledger sync every 15 seconds (near-real-time recovery)

**Implemented:** ✅  
**Future Enhancement:** Apache Kafka for true event-streaming real-time ledger

---

### 7. Automation

**Definition:** Using technology to perform tasks with minimal human intervention.

**In This Project:**
- Automated double-entry ledger creation on every transfer (no manual bookkeeping)
- Automated idempotency checking (prevents human error from retrying requests)
- Automated circuit breaker state transitions (no operator intervention needed)
- Automated pending ledger sync retry (self-healing on service recovery)

**Implemented:** ✅ (LedgerSyncScheduler, IdempotencyService, CircuitBreaker)

---

### 8. Resilience Engineering

**Definition:** Designing systems to maintain acceptable behavior during and after faults.

**In This Project:**

| Pattern | Tool | Behavior |
|---------|------|----------|
| Circuit Breaker | Resilience4j | Stops calling failed service after threshold |
| Retry | Resilience4j | Re-attempts failed ledger calls with backoff |
| Fallback | Resilience4j | Saves to queue when ledger unreachable |
| Compensation | Manual | Refunds debit if credit step fails |
| Idempotency | Custom | Prevents duplicate execution on retry |

**Implemented:** ✅ (Fully tested with circuit breaker fallback scenarios)

---

### 9. Security

**Definition:** Protecting systems, data, and operations from unauthorized access.

**In This Project:**

| Concern | Technique |
|---------|-----------|
| Password storage | BCrypt with cost factor 12 |
| Authentication | JWT HS256 token |
| Authorization | Role-based (ROLE_USER, ROLE_ADMIN) |
| API protection | JWT validated at API Gateway |
| Session-less | Stateless tokens, no server-side sessions |
| No hard-coded secrets | Environment variables / application.yml |

**Implemented:** ✅ (BCrypt + JWT + role enforcement)

---

### 10. Data Consistency

**Definition:** Ensuring data remains accurate, consistent, and reliable across distributed components.

**In This Project:**
- **Pessimistic Locking:** `SELECT FOR UPDATE` prevents concurrent overdrafts
- **Atomic DB Transactions:** Debit + balance update in a single `@Transactional` call
- **Ledger Invariant:** Debit = Credit verified before any entries are persisted
- **Idempotency Records:** Prevent race conditions on concurrent duplicate requests
- **Immutable Ledger:** `@PreUpdate`/`@PreRemove` guards prevent historical modification

**Implemented:** ✅

---

### 11. Event-Driven Architecture (Partial)

**Definition:** Systems where components communicate via events, enabling loose coupling and async processing.

**Current (Synchronous):**
- Transaction Service calls Ledger Service via Feign REST (synchronous)
- CircuitBreaker + Fallback queue simulates event durability

**Future Enhancement (Kafka):**
```
Transaction Service → Kafka Topic "wallet.transfer.completed"
                                │
                    ┌───────────┴─────────────┐
                    ▼                         ▼
             Ledger Consumer          Notification Consumer
         (creates ledger entry)    (sends user notification)
```

**Implemented (Simulated):** ✅  
**Future Enhancement:** Apache Kafka for full decoupling

---

## Summary: Features Implemented vs Proposed

| Feature | Status |
|---------|--------|
| 8 Spring Boot Microservices | ✅ Implemented |
| JWT Authentication & BCrypt | ✅ Implemented |
| API Gateway with JWT Filter | ✅ Implemented |
| Eureka Service Discovery | ✅ Implemented |
| Double-Entry Ledger | ✅ Implemented |
| Ledger Immutability | ✅ Implemented |
| Idempotency Engine | ✅ Implemented |
| Resilience4j Circuit Breaker | ✅ Implemented |
| Pessimistic DB Locking | ✅ Implemented |
| BigDecimal Monetary Arithmetic | ✅ Implemented |
| Swagger/OpenAPI Documentation | ✅ Implemented |
| H2 In-Memory DB (no-install mode) | ✅ Implemented |
| PostgreSQL + Docker Compose | ✅ Implemented |
| JUnit + Mockito Tests | ✅ Implemented |
| Apache Kafka Event Streaming | 🔮 Proposed (Future) |
| Kubernetes Deployment | 🔮 Proposed (Future) |
| Distributed Tracing (Jaeger) | 🔮 Proposed (Future) |
| ML Fraud Detection | 🔮 Proposed (Future) |

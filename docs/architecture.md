# Architecture Documentation

## System Architecture Overview

The Fault-Tolerant Digital Wallet & Real-Time Financial Ledger System follows a **cloud-native microservices architecture** based on SOA (Service-Oriented Architecture) principles.

---

## Architecture Diagram

```
 ┌──────────────────────────────────────────────────────────────────────────┐
 │                         CLIENT LAYER                                      │
 │           (Postman, Web Browser, Mobile Application)                     │
 └─────────────────────────────┬────────────────────────────────────────────┘
                               │ HTTPS Requests
                               ▼
 ┌──────────────────────────────────────────────────────────────────────────┐
 │                      API GATEWAY (:8080)                                  │
 │   • JWT Authentication Filter                                             │
 │   • Dynamic Route Resolution via Eureka                                   │
 │   • CORS Configuration                                                    │
 │   • Load Balancing (Round-Robin)                                          │
 │   • Centralized Error Handling                                            │
 └──────────────┬──────────────────────────────────────────────────────────┘
                │ Service Discovery (lb://service-name)
 ┌──────────────▼──────────────────────────────────────────────────────────┐
 │              EUREKA SERVICE REGISTRY (:8761)                              │
 │   • Service Registration on Startup                                       │
 │   • Heartbeat Monitoring (30s intervals)                                  │
 │   • Auto-removal of Failed Instances (4s eviction)                        │
 └──────────────────────────────────────────────────────────────────────────┘
         │              │            │             │             │
         ▼              ▼            ▼             ▼             ▼
  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌──────────┐  ┌──────────┐
  │   Auth   │  │  User    │  │  Wallet  │  │  Trans.  │  │  Ledger  │
  │  :8081   │  │  :8082   │  │  :8083   │  │  :8084   │  │  :8085   │
  │  H2/PG   │  │  H2/PG   │  │  H2/PG   │  │  H2/PG   │  │  H2/PG   │
  └──────────┘  └──────────┘  └──────────┘  └────┬─────┘  └──────────┘
                                                   │
                                            ┌──────▼─────┐
                                            │  Notif Svc │
                                            │   :8086    │
                                            │  H2/PG     │
                                            └────────────┘
```

---

## Inter-Service Communication

### Synchronous (OpenFeign REST)
```
Transaction Service → Wallet Service    (debit/credit operations)
Transaction Service → Ledger Service    (double-entry posting)
Transaction Service → Notification Svc  (event dispatch)
```

### Fault Tolerance Layer (Resilience4j)
```
Transaction Service
  ├── CircuitBreaker(ledgerServiceCircuitBreaker)
  │     └── Fallback: PendingLedgerSync queue
  └── CircuitBreaker(notificationServiceCircuitBreaker)
        └── Fallback: Log warning, continue
```

### Background Recovery
```
LedgerSyncScheduler (every 15 seconds)
  └── Retry pending_ledger_sync records → Ledger Service
```

---

## SOA Design Principles Applied

| Principle | Implementation |
|-----------|---------------|
| **Service Abstraction** | Each service exposes only REST contracts; internals hidden |
| **Loose Coupling** | Services communicate via API contracts, not shared code |
| **Service Reusability** | Wallet debit/credit used by both direct API and transfers |
| **Autonomy** | Each service has own database, independent deployability |
| **Statelessness** | JWT carries all authentication state, no server sessions |
| **Discoverability** | Eureka registry enables dynamic service location |
| **Composability** | Transfer = Wallet debit + Wallet credit + Ledger + Notification |
| **Interoperability** | REST/JSON standard, Swagger documented |

---

## Security Architecture

```
Client → [HTTPS] → API Gateway
                      │
                      ├── Public paths (no auth): /api/auth/login, /api/auth/register
                      │
                      └── Protected paths: Extract Bearer token
                                │
                                ├── Parse JWT (HS256 signature verification)
                                ├── Check expiration
                                ├── Extract: userId, email, role
                                └── Forward with X-User-Id, X-User-Email, X-User-Role headers
                                        │
                                        └── Downstream services trust headers from Gateway
```

### Password Security
- BCrypt with cost factor 12 (≈250ms hash time — too slow for brute force)
- Passwords never stored, transmitted, or logged in plain text

---

## Financial Transaction Flow

```
POST /api/transactions/transfer
  Idempotency-Key: TXN-12345
  {sourceWalletId, targetWalletId, amount}

  Step 1: Check idempotency cache
    └── If exists → Return cached response (NO double execution)

  Step 2: Validate wallets exist (Feign → Wallet Service)

  Step 3: Debit source wallet (PESSIMISTIC_WRITE lock)
    └── Validate balance >= amount
    └── balance = balance - amount

  Step 4: Credit target wallet (PESSIMISTIC_WRITE lock)
    └── balance = balance + amount

  Step 5: Record Ledger (CircuitBreaker protected)
    └── SUCCESS → DEBIT entry + CREDIT entry saved
    └── FAILURE → Fallback: PendingLedgerSync queue

  Step 6: Dispatch Notifications (CircuitBreaker protected)
    └── Sender notification: "You sent ₹X"
    └── Recipient notification: "You received ₹X"

  Step 7: Store idempotency result

  Return: TransactionResponse with ID and status
```

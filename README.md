# Fault-Tolerant Digital Wallet & Real-Time Financial Ledger System

> **Subject**: SOA Programming and Microservices  
> **Backend Architecture**: Java 21 · Spring Boot 3.3.4 · Spring Cloud 2023.0.3 · Spring Cloud Gateway · Eureka  
> **Persistence**: PostgreSQL · Spring Data JPA · Hibernate 6.5 · Flyway Migrations  
> **Frontend**: React 18 · Vite · React Router 6 · Axios · Modern Financial CSS  

---

## 1. Executive Summary & Problem Statement

Traditional monolithic financial transaction systems present severe operational risks:
- **Single Points of Failure**: A failure in one domain brings down the entire banking workflow.
- **Cascading Outages**: Downstream delays propagate upstream, locking system threads.
- **Double-Spending & Race Conditions**: Inadequate isolation causes duplicate money deductions.
- **Audit Inconsistencies**: Mutable transaction logs lack strict double-entry mathematical proofs ($Debit \equiv Credit$).

This enterprise-grade SOA microservices platform provides a **high-availability, resilient digital wallet with double-entry immutable ledger accounting**, distributed idempotency safeguards, and an interactive **React + Vite single-page application** connected directly through an authenticated API Gateway.

---

## 2. Architecture & Topology

```text
                                ┌───────────────────────────────────────┐
                                │          React + Vite Frontend        │
                                │         (http://localhost:5173)       │
                                └───────────────────┬───────────────────┘
                                                    │ REST + Bearer JWT
                                                    ▼
┌───────────────────────────────┐       ┌───────────────────────────────────────┐
│    Eureka Service Registry    │       │         Spring Cloud Gateway          │
│            :8761              │◀──────┤                :8080                  │
└───────────────┬───────────────┘       └───────────────────┬───────────────────┘
                │ Dynamic Discovery                         │ Route & Inject Headers
                ▼                                           ▼
┌───────────────────┬───────────────────┬───────────────────┬───────────────────┬───────────────────┐
│   Auth Service    │   User Service    │  Wallet Service   │ Transaction Serv. │  Ledger Service   │
│       :8081       │       :8082       │       :8083       │       :8084       │       :8085       │
├───────────────────┼───────────────────┼───────────────────┼───────────────────┼───────────────────┤
│ Flyway V1 Schema  │ Flyway V1 Schema  │ Flyway V1 Schema  │ Flyway V1 Schema  │ Flyway V1 Schema  │
│   wallet_auth_db  │   wallet_user_db  │ wallet_balance_db │wallet_transact_db │  wallet_ledger_db │
└───────────────────┴───────────────────┴───────────────────┴─────────┬─────────┴───────────────────┘
                                                                        │ Feign + Resilience4j
                                                                        ▼
                                                            ┌───────────────────────┐
                                                            │ Notification Service  │
                                                            │         :8086         │
                                                            ├───────────────────────┤
                                                            │   wallet_notif_db     │
                                                            └───────────────────────┘
```

---

## 3. Microservice Matrix

| Service | Port | Database Schema | Primary Role |
|---|---|---|---|
| `service-registry` | **8761** | In-Memory Registry | Eureka service discovery and instance heartbeat monitor |
| `api-gateway` | **8080** | N/A (Reactive) | Single client entry point, JWT verification, and CORS |
| `auth-service` | **8081** | `wallet_auth_db` | BCrypt password hashing, JWT token issue, and refresh |
| `user-service` | **8082** | `wallet_user_db` | User identity profiles, KYC verification, and status |
| `wallet-service` | **8083** | `wallet_balance_db` | Pessimistic concurrency balance engine with versioning |
| `transaction-service` | **8084** | `wallet_transaction_db` | Transfer orchestrator, idempotency keys, and Resilience4j |
| `ledger-service` | **8085** | `wallet_ledger_db` | Immutable double-entry bookkeeping ($Total Debit \equiv Total Credit$) |
| `notification-service` | **8086** | `wallet_notification_db` | Real-time financial notifications journal |
| `frontend` | **5173** | Browser LocalStorage | Modern responsive financial UI in React + Vite |

---

## 4. Key Engineering Guarantees

1. **Double-Entry Ledger Invariant**: Every transfer creates an atomic batch containing a `DEBIT` and `CREDIT` record. Unbalanced transactions are rejected automatically. Records are strictly immutable (`@PreUpdate` / `@PreRemove` reject mutations).
2. **Distributed Idempotency Protection**: Transfers require a unique `Idempotency-Key` (auto-generated as UUID on the UI). Repeated clicks or network retries return the cached transaction response without double-deducting funds.
3. **Pessimistic Concurrency Locking**: Wallet balance mutations acquire a database row-level lock (`SELECT ... FOR UPDATE`), preventing race conditions in parallel operations.
4. **Resilience4j Fault Isolation**: Calls from `transaction-service` to `ledger-service` and `notification-service` are wrapped in Circuit Breakers and Retries. If downstream services experience latency, items are buffered in `pending_ledger_sync` for background recovery.
5. **Accurate Currency Arithmetic**: All balances and operations use `BigDecimal` with scale 4 and `HALF_EVEN` rounding.

---

## 5. Modern Frontend Application (`/frontend`)

The frontend is built with **React 18 + Vite** featuring:
- **Authentication**: JWT login and registration with quick-fill demo buttons (Alice, Bob, Admin).
- **Dashboard**: Real-time balance chips, quick deposit/withdraw/transfer shortcuts, and active transaction logs.
- **Wallet Page**: Balance breakdown, account status, and journal-reconciled ledger sum.
- **Transfer Engine**: 2-step confirmation modal with UUID idempotency generation and double-submission protection.
- **Double-Entry Ledger Auditor**: Transaction-by-transaction debit/credit breakdown, `BALANCED ✓` parity badge, and search by reference.
- **Notification Feed**: Real-time notification journal with unread count badge.
- **Admin Console**: System-wide oversight of registered users, wallets, transaction volume, and service topology.

---

## 6. Database Setup & Flyway Migrations

Each microservice contains Flyway database migration scripts under `src/main/resources/db/migration/`:
- `V1__create_auth_tables.sql`
- `V1__create_user_tables.sql`
- `V1__create_wallet_tables.sql`
- `V1__create_transaction_tables.sql`
- `V1__create_ledger_tables.sql`
- `V1__create_notification_tables.sql`

### Creating PostgreSQL Databases:
Run PostgreSQL locally or in Docker, then create the 6 databases:
```sql
CREATE DATABASE wallet_auth_db;
CREATE DATABASE wallet_user_db;
CREATE DATABASE wallet_balance_db;
CREATE DATABASE wallet_transaction_db;
CREATE DATABASE wallet_ledger_db;
CREATE DATABASE wallet_notification_db;
```

---

## 7. Startup Instructions

### Step 1: Build the Backend
```powershell
& "C:\Users\dhanu\apache-maven-3.9.9\bin\mvn.cmd" clean install -DskipTests
```

### Step 2: One-Click Startup Script
Run the automated startup script that launches all 8 services and the React frontend in sequence:
```powershell
.\start-all-services.ps1
```

### Step 3: Access the System
- **React Frontend UI**: [http://localhost:5173](http://localhost:5173)
- **API Gateway Base**: [http://localhost:8080](http://localhost:8080)
- **Eureka Service Registry**: [http://localhost:8761](http://localhost:8761)
- **Auth Swagger**: [http://localhost:8081/swagger-ui.html](http://localhost:8081/swagger-ui.html)
- **Wallet Swagger**: [http://localhost:8083/swagger-ui.html](http://localhost:8083/swagger-ui.html)
- **Transaction Swagger**: [http://localhost:8084/swagger-ui.html](http://localhost:8084/swagger-ui.html)
- **Ledger Swagger**: [http://localhost:8085/swagger-ui.html](http://localhost:8085/swagger-ui.html)

---

## 8. Academic Demonstration Credentials

| Role | Name | Email | Password | Initial Seed Wallet |
|---|---|---|---|---|
| **Admin** | System Admin | `admin@example.com` | `Admin@123` | Wallet #1 (₹50,000.00) & Administrator Privileges |
| **User A** | Alice Sharma | `alice@example.com` | `Alice@123` | Wallet #2 (₹10,000.00) |
| **User B** | Bob Verma | `bob@example.com` | `Bob@123` | Wallet #3 (₹5,000.00) |

---

## 9. Faculty Viva & SQL Demonstration

Detailed SQL demonstration queries are documented in [`docs/sql-demo.md`](file:///c:/Users/dhanu/Documents/SOA-Project/docs/sql-demo.md) for live database inspection during faculty presentation:
- Invariant zero-sum parity queries ($\Sigma Debits - \Sigma Credits = 0$)
- Wallet balance ledger reconciliation
- Idempotency deduplication records
- Transaction states and failure recovery logs

---

## 10. Automated Test Execution

Run the complete test suite across all microservices:
```powershell
& "C:\Users\dhanu\apache-maven-3.9.9\bin\mvn.cmd" test
```
All unit, integration, and double-entry mathematical tests pass with 0 failures.

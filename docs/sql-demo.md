# Faculty Demonstration SQL Queries

This document provides ready-to-run PostgreSQL queries for faculty review and live project viva demonstration.

---

## 1. Zero-Sum Double-Entry Ledger Parity (Critical Verification)

This query validates the core accounting invariant: **Total Debits ≡ Total Credits** across every completed transaction.

```sql
-- Connect to: wallet_ledger_db
SELECT 
    transaction_id,
    COUNT(id) AS total_entries,
    SUM(CASE WHEN entry_type = 'DEBIT' THEN amount ELSE 0 END) AS total_debits,
    SUM(CASE WHEN entry_type = 'CREDIT' THEN amount ELSE 0 END) AS total_credits,
    (SUM(CASE WHEN entry_type = 'DEBIT' THEN amount ELSE 0 END) - 
     SUM(CASE WHEN entry_type = 'CREDIT' THEN amount ELSE 0 END)) AS parity_difference,
    CASE 
        WHEN SUM(CASE WHEN entry_type = 'DEBIT' THEN amount ELSE 0 END) = 
             SUM(CASE WHEN entry_type = 'CREDIT' THEN amount ELSE 0 END) 
        THEN 'BALANCED (PASSED)' 
        ELSE 'UNBALANCED (VIOLATION)' 
    END AS invariant_status
FROM ledger_entries
GROUP BY transaction_id
ORDER BY transaction_id DESC;
```

---

## 2. Reconcile Account Net Balance from Immutable Journal

Calculates wallet balance directly by summing immutable debits and credits:

```sql
-- Connect to: wallet_ledger_db
SELECT 
    wallet_id,
    SUM(CASE WHEN entry_type = 'CREDIT' THEN amount ELSE 0 END) AS total_credits_received,
    SUM(CASE WHEN entry_type = 'DEBIT' THEN amount ELSE 0 END) AS total_debits_sent,
    (SUM(CASE WHEN entry_type = 'CREDIT' THEN amount ELSE 0 END) - 
     SUM(CASE WHEN entry_type = 'DEBIT' THEN amount ELSE 0 END)) AS net_calculated_balance
FROM ledger_entries
WHERE wallet_id = 1
GROUP BY wallet_id;
```

---

## 3. Wallet State & Concurrency Version Verification

```sql
-- Connect to: wallet_balance_db
SELECT 
    id AS wallet_id,
    user_id,
    balance,
    currency,
    status,
    version AS optimistic_lock_version,
    created_at,
    updated_at
FROM wallets
ORDER BY id ASC;
```

---

## 4. Wallet Transaction Statement Journal

```sql
-- Connect to: wallet_balance_db
SELECT 
    id,
    wallet_id,
    type,
    amount,
    balance_after,
    reference_id,
    description,
    timestamp
FROM wallet_transactions
ORDER BY id DESC;
```

---

## 5. Orchestrated Transactions & Idempotency Key Tracking

```sql
-- Connect to: wallet_transaction_db
SELECT 
    id AS transaction_reference,
    source_wallet_id,
    target_wallet_id,
    amount,
    currency,
    status,
    idempotency_key,
    description,
    created_at,
    updated_at
FROM transactions
ORDER BY created_at DESC;
```

### Idempotency Records Verification:
```sql
-- Connect to: wallet_transaction_db
SELECT 
    id,
    idempotency_key,
    transaction_id,
    status,
    created_at
FROM idempotency_records
ORDER BY id DESC;
```

---

## 6. Authentication Credentials & Roles

```sql
-- Connect to: wallet_auth_db
SELECT 
    id,
    username,
    email,
    password AS bcrypt_hash,
    full_name,
    role,
    enabled,
    created_at
FROM users
ORDER BY id ASC;
```

---

## 7. KYC Identity Profiles

```sql
-- Connect to: wallet_user_db
SELECT 
    id AS user_id,
    full_name,
    email,
    phone_number,
    kyc_status,
    active,
    role
FROM user_profiles
ORDER BY id ASC;
```

---

## 8. Real-Time Notification Log

```sql
-- Connect to: wallet_notification_db
SELECT 
    id,
    user_id,
    type,
    title,
    message,
    amount,
    read_status,
    timestamp
FROM notifications
ORDER BY timestamp DESC;
```

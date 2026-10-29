-- ==========================================================
-- PostgreSQL Database Initialization Script for Microservices
-- Fault-Tolerant Digital Wallet & Real-Time Financial Ledger
-- ==========================================================

-- 1. Auth Service Database
SELECT 'CREATE DATABASE wallet_auth_db'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'wallet_auth_db')\gexec

-- 2. User Service Database
SELECT 'CREATE DATABASE wallet_user_db'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'wallet_user_db')\gexec

-- 3. Wallet / Balance Service Database
SELECT 'CREATE DATABASE wallet_balance_db'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'wallet_balance_db')\gexec

-- 4. Transaction Service Database
SELECT 'CREATE DATABASE wallet_transaction_db'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'wallet_transaction_db')\gexec

-- 5. Double-Entry Ledger Service Database
SELECT 'CREATE DATABASE wallet_ledger_db'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'wallet_ledger_db')\gexec

-- 6. Notification Service Database
SELECT 'CREATE DATABASE wallet_notification_db'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'wallet_notification_db')\gexec

-- Grant full privileges to postgres user
GRANT ALL PRIVILEGES ON DATABASE wallet_auth_db TO postgres;
GRANT ALL PRIVILEGES ON DATABASE wallet_user_db TO postgres;
GRANT ALL PRIVILEGES ON DATABASE wallet_balance_db TO postgres;
GRANT ALL PRIVILEGES ON DATABASE wallet_transaction_db TO postgres;
GRANT ALL PRIVILEGES ON DATABASE wallet_ledger_db TO postgres;
GRANT ALL PRIVILEGES ON DATABASE wallet_notification_db TO postgres;

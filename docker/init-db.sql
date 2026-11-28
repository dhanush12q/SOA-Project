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

-- ==========================================================
-- Optional Seed Data: Dhanush (User & Wallet #4)
-- ==========================================================
-- \c wallet_auth_db
-- INSERT INTO users (id, username, email, password, full_name, role, enabled)
-- VALUES (4, 'dhanush', 'dhanush@example.com', '$2a$10$wEkgm3Ue3m1bY4v7MhXwMe4Q8U9cM8rV5XW0W6Y8lq.0aZ1A3wZ6m', 'Dhanush', 'ROLE_USER', TRUE)
-- ON CONFLICT (email) DO NOTHING;

-- \c wallet_user_db
-- INSERT INTO user_profiles (id, email, full_name, phone_number, address, kyc_status, active, role)
-- VALUES (4, 'dhanush@example.com', 'Dhanush', '+91-9876500000', 'India', 'VERIFIED', TRUE, 'ROLE_USER')
-- ON CONFLICT (email) DO NOTHING;

-- \c wallet_balance_db
-- INSERT INTO wallets (id, user_id, balance, currency, status, version)
-- VALUES (4, 4, 15000.0000, 'INR', 'ACTIVE', 0)
-- ON CONFLICT (user_id) DO NOTHING;


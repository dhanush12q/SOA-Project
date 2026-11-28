
-- V1__create_user_tables.sql
-- User Service Schema

CREATE TABLE IF NOT EXISTS user_profiles (
    id BIGINT PRIMARY KEY,
    email VARCHAR(150) NOT NULL UNIQUE,
    full_name VARCHAR(200) NOT NULL,
    phone_number VARCHAR(30),
    address VARCHAR(500),
    kyc_status VARCHAR(50) NOT NULL DEFAULT 'VERIFIED',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    role VARCHAR(50) NOT NULL DEFAULT 'ROLE_USER',
    created_at TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_user_profiles_email ON user_profiles(email);

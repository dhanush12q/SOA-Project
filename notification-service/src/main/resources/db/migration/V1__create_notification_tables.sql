-- V1__create_notification_tables.sql
-- Notification Service Schema

CREATE TABLE IF NOT EXISTS notifications (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    type VARCHAR(50) NOT NULL,
    title VARCHAR(200) NOT NULL,
    message VARCHAR(1000) NOT NULL,
    amount NUMERIC(19, 4),
    reference_id VARCHAR(100),
    read_status BOOLEAN NOT NULL DEFAULT FALSE,
    timestamp TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_user_notification ON notifications(user_id);
CREATE INDEX IF NOT EXISTS idx_notification_read_status ON notifications(read_status);

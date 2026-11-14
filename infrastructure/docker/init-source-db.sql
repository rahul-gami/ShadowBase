-- Mock Production Database Initialization Script
-- Configured for Debezium CDC Logical Replication

CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    email VARCHAR(255) NOT NULL,
    status VARCHAR(50) DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS user_profiles (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    first_name VARCHAR(100),
    last_name VARCHAR(100),
    phone VARCHAR(50),
    address TEXT,
    bio TEXT,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Ensure full replica identity for CDC capture
ALTER TABLE users REPLICA IDENTITY FULL;
ALTER TABLE user_profiles REPLICA IDENTITY FULL;

-- Initial Seed Data
INSERT INTO users (username, email, status) VALUES
    ('prod_admin', 'admin@production.com', 'ACTIVE'),
    ('prod_operator', 'operator@production.com', 'ACTIVE');

INSERT INTO user_profiles (user_id, first_name, last_name, phone, address, bio) VALUES
    (1, 'Production', 'Administrator', '+1-800-0001', 'HQ Server Room 1', 'Main Root Admin'),
    (2, 'Site', 'Reliability', '+1-800-0002', 'Data Center 4', 'SRE Lead');

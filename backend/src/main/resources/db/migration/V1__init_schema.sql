-- ShadowBase Baseline Schema
-- Target use case: Merging 'users' and 'user_profiles' into a unified schema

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

-- Seed initial mock production data
INSERT INTO users (username, email, status) VALUES
    ('alice_w', 'alice@infotact.com', 'ACTIVE'),
    ('bob_m', 'bob@infotact.com', 'ACTIVE'),
    ('charlie_k', 'charlie@infotact.com', 'PENDING')
ON CONFLICT (username) DO NOTHING;

INSERT INTO user_profiles (user_id, first_name, last_name, phone, address, bio) VALUES
    (1, 'Alice', 'Williams', '+1-555-0101', '101 Silicon Valley Blvd', 'Lead Architect'),
    (2, 'Bob', 'Martin', '+1-555-0102', '202 Clean Code Way', 'Senior Backend Engineer'),
    (3, 'Charlie', 'Kim', '+1-555-0103', '303 Innovation Drive', 'DevOps Specialist')
ON CONFLICT DO NOTHING;

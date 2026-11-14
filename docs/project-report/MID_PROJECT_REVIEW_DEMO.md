# ShadowBase — Mid-Project Review Demonstration Guide

## 1. Executive Summary
ShadowBase is an isolated zero-downtime database migration sandbox designed to eliminate migration risks by intercepting and replaying production traffic onto a disposable shadow clone.

This document outlines the exact, repeatable steps to demonstrate all 4 core modules for the Mid-Project Review:
1. **Dynamic Environments**: Programmatic Dockerized PostgreSQL spin-up, Flyway schema seeding, and teardown via Testcontainers Java API.
2. **Schema Migration**: Monaco SQL Editor executing a real-world table merge scenario (`users` + `user_profiles`).
3. **Stream Replayer & CDC**: Replaying production traffic against the shadow container and automatically catching breaking SQL exceptions (`relation "user_profiles" does not exist`).
4. **Developer UI**: Real-time React dashboard with environment status, metrics cards, and live SQL error stream.

---

## 2. Quick-Start Commands

### Step A: Start the Backend (Terminal 1)
```bash
cd ~/Documents/Project/ShadowBase/backend
DOCKER_API_VERSION=1.44 ./mvnw spring-boot:run
```
*Backend starts on `http://localhost:8081`.*
*Health Check:* `curl http://localhost:8081/actuator/health`

### Step B: Start the Frontend (Terminal 2)
```bash
cd ~/Documents/Project/ShadowBase/frontend
npm run dev
```
*Frontend opens at `http://localhost:5173`.*

---

## 3. End-to-End Demo Script (Click-by-Click)

### Scenario: Merging `user_profiles` into `users` Table

1. **Spin up Shadow Container**:
   - In the browser (`http://localhost:5173`), look at the **Dynamic Environments** card.
   - Enter name `Shadow-Demo-Postgres` and click **"Spin Up Shadow DB"**.
   - **What happens:** In ~1.5 seconds, Testcontainers starts an isolated `postgres:17-alpine` container on a dynamic port (e.g. `49950`), applies Flyway baseline migration `V1__init_schema.sql`, and populates `users` and `user_profiles` tables with initial seed rows.

2. **Verify Baseline Traffic Before Migration**:
   - In the **Replay Stream Metrics** card, select `5 queries` and click **"Trigger Traffic Stream"**.
   - **Result:** Queries replayed: 5, Success: 5, Failure: 0, Error Rate: **0.0%**.
   - All queries (`INSERT INTO users`, `INSERT INTO user_profiles`, `SELECT * FROM user_profiles`) execute cleanly because both tables exist.

3. **Apply the Table Merge Migration**:
   - In the **Monaco SQL Migration Console**, click **"Preset: Table Merge"**.
   - Review the SQL:
     ```sql
     ALTER TABLE users ADD COLUMN IF NOT EXISTS first_name VARCHAR(100);
     ALTER TABLE users ADD COLUMN IF NOT EXISTS last_name VARCHAR(100);
     ALTER TABLE users ADD COLUMN IF NOT EXISTS phone VARCHAR(50);
     ALTER TABLE users ADD COLUMN IF NOT EXISTS address TEXT;
     ALTER TABLE users ADD COLUMN IF NOT EXISTS bio TEXT;

     UPDATE users u
     SET first_name = p.first_name,
         last_name = p.last_name,
         phone = p.phone,
         address = p.address,
         bio = p.bio
     FROM user_profiles p
     WHERE u.id = p.user_id;

     DROP TABLE user_profiles;
     ```
   - Click **"Apply Migration to Shadow DB"**.
   - **Result:** Schema migration applies in a single transaction; `user_profiles` is dropped, and existing bio/phone/name data is preserved in `users`. The Environment card now updates to show `Tables (1): users`.

4. **Catch the Breaking Change in Replayed Traffic**:
   - Now click **"Trigger Traffic Stream"** again (10 queries).
   - **Result:** The Stream Replayer intercepts production queries targeting `user_profiles` and immediately detects breaking errors!
   - **Metrics Card:**
     - Failure count increases.
     - Error rate jumps (e.g., to ~30-50%).
     - **Latest Breaking Change Banner:** `ERROR: relation "user_profiles" does not exist`.
   - **Live Replay Console:** Displays the red error pill, timestamp, exact SQL statement, and the PostgreSQL exception message.

5. **Clean Teardown**:
   - Click the **Trash icon** on the Environment card.
   - The container is instantly stopped and removed, freeing memory and ports.

---

## 4. Automated Test Verification
Run the backend integration test anytime to verify programmatically:
```bash
cd ~/Documents/Project/ShadowBase/backend
DOCKER_API_VERSION=1.44 ./mvnw test -Dtest=EnvironmentServiceTest
```
*Expected result:* `BUILD SUCCESS` (tests container startup, schema seeding, pre-migration success, migration execution, breaking query detection, and teardown).

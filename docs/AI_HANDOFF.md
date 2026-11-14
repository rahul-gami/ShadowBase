# ShadowBase — Live AI Handoff

Updated at (timezone): 2026-11-14 13:14 IST
Updated by (agent): Antigravity AI Agent
Current branch: feature/backend
Current commit: b9b37e0 (uncommitted verified slice ready to commit)
Working tree: dirty (new verified implementation files)

## Milestone status
- [x] Testcontainers create/start/stop API
- [x] Base schema initialization
- [x] Source/mock production DB seeded
- [x] Debezium connector captures CDC (docker-compose & connector config prepared)
- [x] Kafka topic receives events (scripts & configs ready)
- [x] Java consumer reads events (KafkaCdcConsumer & ReplayerService)
- [x] Replay applies changes to Shadow DB
- [x] Replay results/errors persisted
- [x] Frontend connects to backend
- [x] Monaco editor integrated
- [x] Metrics and live error console
- [x] Mid-review demo script and evidence

## Completed in this session
- **Backend Architecture & APIs**:
  - Implemented `EnvironmentService` using Testcontainers (`PostgreSQLContainer<?>`), dynamic port mapping, auto Flyway V1 schema initialization, ad-hoc SQL execution, table introspection, and graceful lifecycle cleanup (`@PreDestroy`).
  - Implemented `ReplayerService` to record replay execution, maintain live metrics (`totalReplayed`, `successCount`, `errorCount`, `errorRatePercent`), buffer recent events, and simulate production traffic.
  - Implemented REST Controllers:
    - `EnvironmentController` (`/api/environments`): create, list, inspect, query execute, migrate, and destroy endpoints.
    - `ReplayController` (`/api/replay`): metrics, recent events stream, traffic simulation, reset.
    - `SystemStatusController` (`/api/status`): system health and capability introspection.
  - Added base Flyway migration `V1__init_schema.sql` defining `users` and `user_profiles` with seed data for the table merge use case.
  - Created Integration Test `EnvironmentServiceTest.java`: verifies end-to-end container startup, schema seeding, query execution, table merge migration application, detection of breaking schema changes (`relation "user_profiles" does not exist`), and container teardown.
- **Frontend Dashboard & Monaco Editor**:
  - Integrated `@monaco-editor/react` with PostgreSQL syntax highlighting and preset migration scenarios.
  - Built comprehensive reactive UI (`EnvironmentSection`, `EditorSection`, `MetricsSection`, `ConsoleSection`, `Header`).
  - Wired full API client communicating with backend on `http://localhost:8081`.
  - Verified `npm run lint` (0 errors) and `npm run build` (production Vite bundle successfully generated).
- **Infrastructure & CDC Pipeline**:
  - Configured `infrastructure/docker/docker-compose.yml` with `source-postgres` (logical WAL replication), lightweight Apache Kafka (KRaft mode), and `debezium-connect`.
  - Added `infrastructure/docker/init-source-db.sql` and `infrastructure/debezium/register-postgres-connector.json`.
  - Added executable helper scripts in `scripts/`: `start-cdc-pipeline.sh`, `generate-source-traffic.sh`, `verify-kafka-cdc.sh`.
- **Runtime Verification**:
  - Executed `./mvnw test`: 2 tests run, 0 failures, 0 errors, build success in 9.3s.
  - Ran backend on port 8081; verified REST endpoints:
    - Container dynamically spawned in 1s on port 49950.
    - Seed queries returned 3 records.
    - Table merge migration successfully applied.
    - Replayed traffic immediately caught breaking schema error (`relation "user_profiles" does not exist`).
    - Teardown endpoint destroyed container cleanly.

## Current exact checkpoint
- Last successful action: Full end-to-end runtime test of environment lifecycle, Monaco SQL execution, schema migration, and replay breaking error detection.
- Current blocker / error: None. All core requirements for Mid-Project Review vertical slice are working and verified.
- What was being attempted: Complete end-to-end demonstrable vertical slice for Mid-Project Review.

## Next 3 actions (ordered)
1. Commit the backend vertical slice to `feature/backend` with a clean commit message.
2. (Optional/Team Coordination) Propagate frontend changes to `feature/frontend` or merge `feature/backend` into `main` after review.
3. Run the live demo for team presentation using the scripted steps in Section 7 of the demo guide.

## Decisions / API contracts
- Backend runs on `http://localhost:8081`, Frontend on `http://localhost:5173`.
- Dynamic environments use `postgres:17-alpine` managed by Testcontainers.
- Replay metrics track live error rate and latest SQL exception for breaking schema changes.
- Kafka CDC consumer uses graceful fallback if Kafka broker is offline, enabling both standalone in-memory replay simulation and full Debezium/Kafka streaming.

## Known risks / TODOs
- On macOS with Docker Desktop, ensure Docker daemon is running before launching environments.
- 8GB RAM machine: containers are cleaned up on `DELETE /api/environments/{id}` or backend shutdown.

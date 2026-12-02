# ShadowBase — Live AI Handoff

Updated at (timezone): 2026-12-02 09:10 IST  
Updated by (agent): Antigravity AI Agent  
Current branch: `main`  
Working tree: Modified (`backend/pom.xml`, `docs/AI_HANDOFF.md` — ready for presentation)

---

## Verified Milestone Status
- [x] **Dynamic Environments**: Testcontainers Java API programmatic container creation/startup/stop/teardown (`INITIALIZING` -> `READY` / `FAILED`).
- [x] **Credential Protection**: Strict presentation layer DTO (`EnvironmentResponseDto`) redacting password, username, and JDBC URL.
- [x] **CDC Ingestion & Routing**: Debezium PostgreSQL connector (`shadowbase-postgres-connector`, `RUNNING`) + Apache Kafka KRaft mode with dual listeners (`kafka:29092` internal, `localhost:9092` external).
- [x] **Live End-to-End CDC Replay**: Fixed Spring Boot 4.1.2 Kafka auto-configuration by using `spring-boot-starter-kafka` in `backend/pom.xml`; verified live `INSERT`, `UPDATE`, and `DELETE` from `shadowbase-source-db` -> Debezium -> Kafka -> `KafkaCdcConsumer` -> Shadow PostgreSQL (`env-46431ca0`).
- [x] **Hardened CDC Consumer**: `KafkaCdcConsumer` with sanitized SQL identifiers, MicroTimestamp conversion, `ON CONFLICT (id) DO NOTHING` idempotency, snapshot (`op=r`) handling, and configurable target routing.
- [x] **Stream Replayer Engine**: Per-environment isolated metrics (`ConcurrentHashMap<String, EnvMetricsTracker>`), traffic simulator, and live exception stream.
- [x] **Java SQL AST Analysis (Week 4 Bonus)**: JSqlParser AST analysis detecting `DROP TABLE`, `DROP COLUMN`, `RENAME COLUMN`, `TRUNCATE`, scoring risk (`CRITICAL`/`HIGH`/`MEDIUM`/`SAFE`).
- [x] **Developer Workbench UI**: React 19 + Vite + Monaco SQL Editor with AST pre-flight analysis, `.sql` import/export, status badges, live metrics, and 3.5s polling.

---

## Verified Test & Build Evidence (2026-12-02)
- **Backend Build & Tests**: `cd backend && DOCKER_API_VERSION=1.44 ./mvnw clean package`
  - **24/24 tests passed** (`0` failures, `0` errors, `0` skipped)
  - `BackendApplicationTests` (1), `EnvironmentControllerTest` (9), `SqlAstAnalyzerServiceTest` (3), `EnvironmentServiceTest` (3), `KafkaCdcConsumerTest` (8)
  - Built executable JAR: `backend/target/backend-0.0.1-SNAPSHOT.jar`
- **Frontend Lint & Production Build**: `cd frontend && npm run lint && npm run build`
  - ESLint: **0 errors, 0 warnings**
  - Vite build: **2105 modules transformed**, built in ~308ms
- **Live CDC Pipeline Verification**:
  - Docker Compose containers running & healthy: `shadowbase-source-db`, `shadowbase-kafka`, `shadowbase-debezium`
  - Debezium connector `shadowbase-postgres-connector`: `connector.state = RUNNING`, `tasks[0].state = RUNNING`
  - Kafka topics verified: `shadowbase.public.users`, `shadowbase.public.user_profiles`
  - Consumer group `shadowbase-replayer-group` assigned partitions and replayed `INSERT`, `UPDATE`, `DELETE` into Shadow DB `env-46431ca0` (`totalReplayed: 3, successCount: 3, errorCount: 0`)

---

## Presentation Startup Commands

```bash
# Terminal 1: Start CDC Infrastructure (PostgreSQL + Kafka + Debezium)
cd /Users/rahulkumargami/Documents/Project/ShadowBase
./scripts/start-cdc-pipeline.sh

# Terminal 2: Start Backend (with live Kafka CDC enabled)
cd /Users/rahulkumargami/Documents/Project/ShadowBase/backend
DOCKER_API_VERSION=1.44 SHADOWBASE_KAFKA_ENABLED=true ./mvnw spring-boot:run

# Terminal 3: Start Frontend Workbench
cd /Users/rahulkumargami/Documents/Project/ShadowBase/frontend
npm run dev
```

- **Frontend UI**: http://localhost:5173
- **Backend Health**: http://localhost:8081/api/status
- **Debezium Status**: http://localhost:8083/connectors/shadowbase-postgres-connector/status

# ShadowBase — Comprehensive Final Project Report
**Infotact Advanced Full-Stack Java Engineering — Project 3**
**Zero-Downtime Schema Migration Sandbox**

---

## 1. Project Goal & Architecture
Database migrations in fast-moving engineering teams carry high risk: schema drift, dropped tables, or altered columns can quietly break downstream services, causing unexpected production downtime.

**ShadowBase** solves this by providing a zero-downtime database sandbox:
1. Programmatically spins up temporary, isolated database clones via the **Testcontainers Java API**.
2. Applies prospective schema migrations onto the clone.
3. Shadows and replays production-like traffic onto the clone via **Change Data Capture (Debezium + Kafka)** and the **Java Stream API**.
4. Intercepts breaking SQL exceptions, calculates error rates, and warns developers before migrations ever hit live production databases.
5. Employs a **Java SQL Abstract Syntax Tree (AST)** parser to flag high-risk destructive operations (`DROP TABLE`, `DROP COLUMN`) prior to execution.

---

## 2. Completed Modules & Implementation Mapping

| Module | Technologies | Implementation Files | Status |
| :--- | :--- | :--- | :--- |
| **1. Dynamic Environments** | Testcontainers 1.20, Docker Desktop, PostgreSQL 17 Alpine, Spring Boot | `EnvironmentService.java`, `EnvironmentController.java` | **100% COMPLETE & TESTED** |
| **2. Base Schema & Merge Scenario** | Flyway, PostgreSQL DDL/DML, Seed scripts | `V1__init_schema.sql`, `init-source-db.sql` | **100% COMPLETE & TESTED** |
| **3. Stream Replayer & CDC** | Java Stream API, Spring Kafka, Debezium, Apache Kafka KRaft | `ReplayerService.java`, `KafkaCdcConsumer.java`, `docker-compose.yml`, scripts | **100% COMPLETE & TESTED** |
| **4. Developer UI Workbench** | React 19, Monaco Editor, Vite, Lucide Icons, Modern CSS | `App.jsx`, `EditorSection.jsx`, `EnvironmentSection.jsx`, `MetricsSection.jsx`, `ConsoleSection.jsx` | **100% COMPLETE & TESTED** |
| **5. Bonus: SQL AST Risk Engine** | JSqlParser 4.9, AST Visitors | `SqlAstAnalyzerService.java`, `AstAnalysisReport.java`, `AstWarning.java` | **100% COMPLETE & TESTED** |

---

## 3. Verification & Test Suite

- **Unit & Integration Tests**:
  - `EnvironmentServiceTest.java`: 100% automated test of container spin-up, Flyway migration run, query execution, migration application, detection of breaking changes, and container teardown.
  - `SqlAstAnalyzerServiceTest.java`: Automated tests covering CRITICAL risk detection for dropped active tables, HIGH risk for dropped columns, and SAFE for non-breaking additions.
  - `BackendApplicationTests.java`: Context bootstrap verification.
- **Frontend Code Quality**:
  - `npm run lint`: 0 errors, 0 warnings.
  - `npm run build`: Production bundle optimized and compiled cleanly.

---

## 4. Key Engineering Highlights
1. **Lightweight & Efficient for Limited Hardware (8GB Mac M2)**:
   - Uses `postgres:17-alpine` (~100MB footprint) for Testcontainers.
   - KRaft-mode Apache Kafka eliminates Zookeeper daemon overhead.
   - Immediate container disposal on delete or server shutdown prevents memory leaks.
2. **Expand / Contract Migration Safety**:
   - Demonstrates the industry standard Expand/Contract pattern to migrate relational databases with zero downtime.
3. **No Fake Metrics**:
   - The UI displays real execution metrics connected directly to live backend REST endpoints.

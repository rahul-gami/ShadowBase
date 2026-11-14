# ShadowBase Architecture & System Design

```
+-----------------------------------------------------------------------------------+
|                                 DEVELOPER UI                                      |
|   React 19 + Monaco SQL Editor + Real-time Metrics & Live Exception Console       |
+------------------------------------------+----------------------------------------+
                                           | HTTP / REST (8081)
                                           v
+-----------------------------------------------------------------------------------+
|                             SHADOWBASE SPRING BOOT BACKEND                        |
|                                                                                   |
|  +-----------------------+  +-----------------------+  +-----------------------+  |
|  | EnvironmentService    |  | ReplayerService       |  | SqlAstAnalyzerService |  |
|  | - Testcontainers API  |  | - Replay engine       |  | - JSqlParser AST      |  |
|  | - Port mapping        |  | - Metrics counter     |  | - Breaking change     |  |
|  | - Schema provisioner  |  | - Live exception ring |  |   risk predictor      |  |
|  +-----------+-----------+  +-----------+-----------+  +-----------------------+  |
|              |                          |                                         |
|              | Docker API               | JDBC Traffic                            |
|              v                          v                                         |
+--------------+--------------------------+-----------------------------------------+
|                                  DOCKER ENGINE                                    |
|                                                                                   |
|  +-----------------------------------------------------------------------------+  |
|  | Disposable Shadow DB Container (postgres:17-alpine)                         |  |
|  | - Dynamic port (e.g. 49950)                                                 |  |
|  | - Baseline Schema: users + user_profiles                                     |  |
|  | - Receives Migration: Merge user_profiles -> users                          |  |
|  | - Catches Breaking SQL Exceptions under Replayed Traffic                    |  |
|  +-----------------------------------------------------------------------------+  |
|                                                                                   |
|  +----------------------+    +--------------------+    +-----------------------+  |
|  | Mock Production DB   | -> | Debezium Connect   | -> | Apache Kafka (KRaft)  |  |
|  | wal_level=logical    |    | (PostgresConnector)|    | Topics:               |  |
|  | Port 5433            |    | Port 8083          |    | shadowbase.public.*   |  |
|  +----------------------+    +--------------------+    +-----------------------+  |
+-----------------------------------------------------------------------------------+
```

## Core Architectural Components

### 1. Dynamic Environment Orchestrator (`EnvironmentService`)
- Uses Testcontainers Java API to spin up on-demand, isolated PostgreSQL containers.
- Maps ports dynamically to avoid port collisions on developer workstations.
- Automatically initializes the database with Flyway versioned migrations (`V1__init_schema.sql`).
- Cleans up containers on explicit REST `DELETE` calls and automatically upon JVM shutdown via `@PreDestroy`.

### 2. SQL Abstract Syntax Tree (AST) Analyzer (`SqlAstAnalyzerService`)
- Evaluates migration scripts before execution using `JSqlParser`.
- Identifies destructive schema changes (`DROP TABLE`, `DROP COLUMN`, `RENAME COLUMN`, `TRUNCATE`).
- Cross-references changes against active database traffic to classify risk (`SAFE`, `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`).
- Provides recommendations (e.g., Expand/Contract migration pattern).

### 3. Change Data Capture & Stream Replayer (`ReplayerService` & `KafkaCdcConsumer`)
- Captures row-level CDC events via Debezium and Kafka topic partitions.
- Replays queries in real-time onto the shadow container.
- Intercepts and logs SQL exceptions when replayed traffic hits incompatible schema modifications.

### 4. Developer Workbench UI
- Monaco Editor configured with SQL dialect support and preset scenarios.
- Live metrics dashboard calculating error rates, throughput, and latest exceptions.
- Terminal-style exception stream displaying timestamps, offending queries, and PostgreSQL error details.

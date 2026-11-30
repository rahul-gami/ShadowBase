# ShadowBase

### Zero-Downtime Database Schema Migration Sandbox

ShadowBase is an advanced full-stack Java engineering project designed to simulate, analyze, and validate database schema migrations in an isolated shadow environment before they are applied to production systems.

It helps developers identify potentially breaking database changes, analyze migration risks, and replay simulated production traffic against a shadow database to evaluate migration compatibility, query failures, and performance metrics.

By combining isolated PostgreSQL environments, SQL analysis, traffic replay, and CDC infrastructure, ShadowBase provides a safer and more reliable approach to database schema evolution.

## Key Features

- **Isolated Shadow Databases:** Spin up disposable PostgreSQL environments using Testcontainers without affecting production databases.
- **SQL Migration Testing:** Execute schema migrations against isolated database instances and validate their impact.
- **SQL AST Risk Analysis:** Analyze migration statements and identify potentially destructive schema changes such as dropping tables, columns, or renaming database objects.
- **Traffic Replay Simulation:** Simulate database queries and replay workloads against migrated schemas to detect compatibility issues.
- **Real-Time Metrics:** Monitor query success rates, failures, replay statistics, and migration impact.
- **CDC Infrastructure:** Integrate Kafka and Debezium for change data capture from PostgreSQL.
- **Interactive SQL Workbench:** Write, execute, and analyze SQL queries through a Monaco-based editor.
- **Environment Management:** Create, monitor, and destroy isolated shadow database environments.
- **Developer Dashboard:** Visualize migration results, database environment status, replay events, and system metrics.

## Tech Stack

| Technology | Purpose |
|---|---|
| Java | Backend development |
| Spring Boot | REST API and application architecture |
| PostgreSQL | Relational database |
| Testcontainers | Isolated database environments |
| Flyway | Database schema migrations |
| JSqlParser | SQL AST analysis |
| Apache Kafka | Event streaming |
| Debezium | Change Data Capture |
| React | Frontend UI |
| Vite | Frontend development and build |
| Monaco Editor | Interactive SQL editor |
| Docker | Containerized infrastructure |
| Maven | Backend build and dependency management |

## Project Goal

The primary goal of ShadowBase is to reduce the risk of database schema changes by testing migrations in an isolated environment, evaluating their compatibility with existing workloads, and identifying potential failures before production deployment.

ShadowBase follows the concept of safe database evolution through migration validation, workload simulation, and risk analysis.


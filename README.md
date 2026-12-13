# ShadowBase

### Zero-Downtime Database Schema Migration Sandbox

**Test schema changes in isolated environments. Detect migration risks before they reach production.**

ShadowBase is a full-stack database migration validation platform built with Java, Spring Boot, React, PostgreSQL, and Docker. It gives developers a controlled environment to inspect proposed SQL changes, run migrations against disposable PostgreSQL instances, and evaluate how database workloads behave after a schema change.

The project brings together isolated shadow databases, SQL Abstract Syntax Tree (AST) analysis, workload replay, monitoring, and an optional Change Data Capture (CDC) pipeline.

> ShadowBase is a migration-testing and risk-analysis sandbox. It helps surface potential issues before deployment; it does not guarantee zero downtime or replace production release procedures.

---

## Contents

- [Why ShadowBase?](#why-shadowbase)
- [Features](#features)
- [Architecture](#architecture)
- [How It Works](#how-it-works)
- [Technology Stack](#technology-stack)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
- [Running the CDC Pipeline](#running-the-cdc-pipeline-optional)
- [REST API](#rest-api)
- [Testing and Quality Checks](#testing-and-quality-checks)
- [Configuration](#configuration)
- [Safety Notes](#safety-notes)
- [Documentation](#documentation)
- [Roadmap](#roadmap)
- [Contributing](#contributing)

---

## Why ShadowBase?

Database schema changes can break application queries when a table, column, data type, or constraint changes. Testing a migration directly against a production database is risky, while testing only against an empty local database may miss workload compatibility problems.

ShadowBase provides a separate place to:

- Create disposable PostgreSQL shadow environments.
- Inspect SQL migration statements before applying them.
- Execute queries and schema changes in an isolated database.
- Replay simulated or captured database changes against a shadow environment.
- Review replay events, failures, and metrics from a developer dashboard.

The goal is to make schema changes easier to reason about and safer to validate before a production release.

## Features

### Isolated Shadow Environments

- Create and manage temporary PostgreSQL environments through the backend.
- Use Testcontainers to provision disposable database containers.
- Initialize environments with the project's baseline schema.
- Execute SQL and apply migration scripts inside the selected environment.
- Destroy environments when validation is complete.

### SQL AST Risk Analysis

- Parse SQL using JSqlParser rather than relying only on plain-text matching.
- Inspect potentially destructive operations such as `DROP TABLE`, `DROP COLUMN`, `RENAME COLUMN`, and `TRUNCATE`.
- Produce a structured analysis report with risk information, warnings, and recommendations.
- Help developers consider safer migration approaches, including expand-and-contract.

### Workload Replay and Metrics

- Simulate database traffic against a selected shadow environment.
- Record replay events and query outcomes.
- Track replay totals, successful operations, errors, and error rate.
- Filter and inspect recent events in the dashboard.
- Reset replay metrics when starting a new validation run.

### CDC Infrastructure (Optional)

- Provide a PostgreSQL logical-replication source database.
- Use Debezium to capture database changes.
- Publish change events through Apache Kafka.
- Consume CDC events in the backend and route supported changes to configured shadow environments.

The CDC pipeline is optional for local development and is disabled in the backend configuration by default.

### Developer Workbench

- React-based dashboard for environment and system status.
- Monaco-powered SQL editor.
- SQL analysis, query execution, and migration actions.
- Environment details and table information.
- Replay metrics and a searchable event console.
- Architecture overview interface.

---

## Architecture

```mermaid
flowchart TB
    Dev[Developer] --> UI[React + Vite Dashboard]
    UI --> API[Spring Boot REST API]

    API --> ENV[EnvironmentService]
    API --> AST[SQL AST Analyzer]
    API --> REPLAY[ReplayerService]
    API --> STATUS[System Status]

    ENV --> TC[Testcontainers]
    TC --> SHADOW[(Disposable PostgreSQL Shadow DB)]
    AST --> PARSER[JSqlParser]
    REPLAY --> SHADOW

    SOURCE[(Source PostgreSQL)] --> DBZ[Debezium]
    DBZ --> KAFKA[Apache Kafka]
    KAFKA --> CONSUMER[KafkaCdcConsumer]
    CONSUMER --> SHADOW
```

### Main Components

| Component | Responsibility |
|---|---|
| React + Vite frontend | Developer dashboard, SQL workbench, environment controls, and replay visualization. |
| Spring Boot backend | REST APIs and coordination of environment, analysis, replay, and status services. |
| EnvironmentService | Creates, lists, queries, migrates, and destroys shadow environments. |
| SqlAstAnalyzerService | Parses migration SQL and returns structured risk analysis. |
| ReplayerService | Simulates/replays workload events and maintains replay metrics. |
| KafkaCdcConsumer | Consumes CDC messages and builds supported SQL operations for target environments. |
| Testcontainers | Starts isolated PostgreSQL containers for shadow environments. |
| Flyway | Applies the backend application's versioned database migrations. |
| Debezium + Kafka | Optional CDC capture and event-streaming infrastructure. |

## How It Works

1. **Create an environment** – The developer creates a shadow environment from the dashboard or REST API.
2. **Initialize the database** – The backend provisions a disposable PostgreSQL container and initializes its baseline schema.
3. **Analyze the migration** – The SQL AST analyzer inspects the proposed migration and returns warnings and a risk assessment.
4. **Run the migration** – The developer applies the SQL migration to the selected shadow database.
5. **Exercise the schema** – SQL queries or replay traffic are executed against the environment.
6. **Inspect the outcome** – The dashboard displays query results, replay events, and metrics to help identify compatibility problems.
7. **Clean up** – The developer destroys the temporary environment when finished.

## Technology Stack

| Area | Technologies |
|---|---|
| Backend language | Java 25 (configured in Maven) |
| Backend framework | Spring Boot 4.1.2 |
| API | Spring Web MVC / REST |
| Persistence | Spring Data JPA, PostgreSQL |
| Schema migration | Flyway |
| SQL parsing | JSqlParser 4.9 |
| Isolated databases | Testcontainers 1.20.4, PostgreSQL 17 image |
| Event streaming | Apache Kafka 3.8.0 |
| Change Data Capture | Debezium Connect 2.7.3.Final |
| Frontend | React 19, JavaScript, Vite 8 |
| SQL editor | Monaco Editor React |
| UI icons | lucide-react |
| Infrastructure | Docker Compose |
| Build tools | Maven Wrapper, npm |

---

## Project Structure

```text
ShadowBase/
├── backend/
│   ├── src/main/java/com/shadowbase/
│   │   ├── controller/       # REST controllers
│   │   ├── model/            # DTOs and domain models
│   │   └── service/          # Environment, analysis, replay, and CDC logic
│   ├── src/main/resources/
│   │   ├── application.yaml # Backend configuration
│   │   └── db/migration/     # Flyway migration scripts
│   ├── src/test/             # Backend tests
│   ├── pom.xml
│   └── mvnw
├── frontend/
│   ├── src/
│   │   ├── api/              # Backend API client
│   │   ├── components/       # Dashboard components
│   │   └── assets/           # Frontend assets
│   ├── package.json
│   └── vite.config.js
├── infrastructure/
│   ├── docker/
│   │   ├── docker-compose.yml
│   │   └── init-source-db.sql
│   └── debezium/
│       └── register-postgres-connector.json
├── scripts/
│   ├── start-cdc-pipeline.sh
│   ├── generate-source-traffic.sh
│   └── verify-kafka-cdc.sh
├── stream-replayer/
├── docs/
│   ├── api/                  # API reference
│   ├── architecture/         # Architecture documentation
│   ├── database/             # Schema design
│   ├── project-report/       # Project reports and demo notes
│   ├── setup/                # Developer setup guide
│   └── AI_HANDOFF.md         # Development handoff notes
└── README.md
```

---

## Getting Started

### Prerequisites

Install the following tools before running the project:

- **JDK 25** (the Maven project is configured for Java 25)
- **Docker Desktop** with Docker Engine running
- **Node.js and npm** (Node.js 22+ is recommended by the developer setup guide)
- **PostgreSQL** for the backend application's configured datasource
- **Git**

Maven is not required globally because the repository includes the Maven Wrapper (`./mvnw`).

### 1. Clone the Repository

```bash
git clone https://github.com/rahul-gami/ShadowBase.git
cd ShadowBase
```

### 2. Configure the Backend Database

The backend's `application.yaml` is configured to connect to a local PostgreSQL database:

```text
Host:     localhost
Port:     5432
Database: shadowbase_db
```

Create the database and a local PostgreSQL role with appropriate privileges, or update the datasource settings to match your local setup.

Open:

```text
backend/src/main/resources/application.yaml
```

Update the datasource URL, username, and password for your machine. Do not commit real credentials. The backend uses Flyway for schema migration and Hibernate is configured with `ddl-auto: validate`.

### 3. Start the Backend

From the repository root:

```bash
cd backend
DOCKER_API_VERSION=1.44 ./mvnw spring-boot:run
```

The backend listens at:

- API base: `http://localhost:8081/api`
- System status: `http://localhost:8081/api/status`
- Actuator health: `http://localhost:8081/actuator/health`

Docker must be running because shadow environments are provisioned through Testcontainers.

### 4. Start the Frontend

Open a second terminal at the repository root:

```bash
cd frontend
npm install
npm run dev
```

Open the Vite URL shown in the terminal (normally `http://localhost:5173`).

The frontend API client defaults to `http://localhost:8081/api`. To use a different backend URL, set `VITE_API_BASE` in the frontend environment before starting Vite.

### 5. Run the Backend Tests

From the repository root:

```bash
cd backend
DOCKER_API_VERSION=1.44 ./mvnw test
```

Some environment tests use Testcontainers, so Docker must be available.

---

## Running the CDC Pipeline (Optional)

The CDC stack runs a mock source PostgreSQL database, Kafka in KRaft mode, and Debezium Connect. It is separate from the basic frontend/backend startup flow.

### Start the Services and Register the Connector

Run from the repository root:

```bash
./scripts/start-cdc-pipeline.sh
```

Configured local endpoints:

| Service | Local address |
|---|---|
| Source PostgreSQL | `localhost:5433` |
| Kafka broker | `localhost:9092` |
| Debezium Connect REST API | `http://localhost:8083` |
| Connector status | `http://localhost:8083/connectors/shadowbase-postgres-connector/status` |

### Enable the Backend Kafka Consumer

Start the backend with Kafka consumption explicitly enabled:

```bash
cd backend
DOCKER_API_VERSION=1.44 SHADOWBASE_KAFKA_ENABLED=true ./mvnw spring-boot:run
```

Set a target shadow environment when required by your test scenario:

```bash
DOCKER_API_VERSION=1.44 SHADOWBASE_KAFKA_ENABLED=true SHADOWBASE_KAFKA_TARGET_ENV=env-your-id ./mvnw spring-boot:run
```

Replace `env-your-id` with an environment ID returned by the application. Do not use a production database as the CDC source for local experiments.

### Generate and Verify Source Traffic

From the repository root, generate sample source-database activity:

```bash
./scripts/generate-source-traffic.sh 10
```

Inspect Kafka topics and sample events:

```bash
./scripts/verify-kafka-cdc.sh
```

Stop the optional infrastructure when finished:

```bash
docker compose -f infrastructure/docker/docker-compose.yml down
```

To remove the Compose volumes as well (this deletes local CDC service data):

```bash
docker compose -f infrastructure/docker/docker-compose.yml down -v
```

---

## REST API

Base URL: `http://localhost:8081/api`

### Environment API

| Method | Endpoint | Purpose |
|---|---|---|
| `POST` | `/environments` | Create a shadow environment. Optional JSON body: `{"name":"my-shadow-db"}`. |
| `GET` | `/environments` | List environments. |
| `GET` | `/environments/{id}` | Get an environment by ID. |
| `DELETE` | `/environments/{id}` | Destroy an environment. |
| `POST` | `/environments/{id}/execute` | Execute SQL in an environment. Body: `{"sql":"SELECT * FROM users"}`. |
| `POST` | `/environments/{id}/migrate` | Apply migration SQL. Body: `{"sql":"ALTER TABLE users ADD COLUMN bio TEXT"}`. |
| `POST` | `/environments/{id}/analyze` | Analyze SQL in the context of an environment. Body: `{"sql":"DROP TABLE user_profiles"}`. |
| `POST` | `/environments/analyze` | Analyze SQL without selecting an environment. Body: `{"sql":"DROP TABLE user_profiles"}`. |

### Replay API

| Method | Endpoint | Purpose |
|---|---|---|
| `GET` | `/replay/metrics?environmentId={id}` | Get replay metrics, optionally filtered by environment. |
| `GET` | `/replay/events?environmentId={id}&limit=50` | Get recent replay events. |
| `POST` | `/replay/simulate` | Simulate traffic. Body: `{"environmentId":"env-id","count":10}`. |
| `POST` | `/replay/reset?environmentId={id}` | Reset replay metrics, optionally for one environment. |

### System Status API

| Method | Endpoint | Purpose |
|---|---|---|
| `GET` | `/status` | Return backend and environment status information. |

For request/response examples, see [`docs/api/API_REFERENCE.md`](docs/api/API_REFERENCE.md).

---

## Testing and Quality Checks

### Backend

```bash
cd backend
DOCKER_API_VERSION=1.44 ./mvnw test
```

Backend tests are located under `backend/src/test/java` and cover application startup, environment controller/service behavior, SQL AST analysis, and Kafka CDC consumer behavior.

### Frontend

```bash
cd frontend
npm install
npm run lint
npm run build
```

### Infrastructure

For the optional CDC stack, use the helper scripts:

```bash
./scripts/start-cdc-pipeline.sh
./scripts/generate-source-traffic.sh 10
./scripts/verify-kafka-cdc.sh
```

---

## Configuration

The main backend configuration is:

```text
backend/src/main/resources/application.yaml
```

| Setting | Default | Description |
|---|---|---|
| `spring.datasource.url` | `jdbc:postgresql://localhost:5432/shadowbase_db` | Backend application database URL. |
| `server.port` | `8081` | Backend HTTP port. |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | Kafka bootstrap address. |
| `SHADOWBASE_KAFKA_ENABLED` | `false` | Enables Kafka listener startup and CDC consumer behavior. |
| `SHADOWBASE_KAFKA_TARGET_ENV` | empty | Optional target shadow environment ID for CDC routing. |
| `VITE_API_BASE` | `http://localhost:8081/api` | Frontend API base URL. |

Use environment variables or a local, untracked configuration file for machine-specific credentials and settings.

## Safety Notes

- ShadowBase is intended for isolated validation. Do not point experimental migration commands at production databases.
- Use synthetic or appropriately sanitized data in local and test environments.
- Review SQL analysis warnings; automated analysis is a guide, not a guarantee that a migration is safe.
- Back up important databases and maintain a tested recovery plan before production schema changes.
- Keep passwords, tokens, and private connection details out of Git.
- The CDC Compose configuration uses sample credentials for a local mock database only. Do not reuse them in a real environment.
- Destroy disposable shadow environments when they are no longer needed.

## Documentation

More detailed project documentation is available in the [`docs/`](docs/) directory:

- [Developer Setup Guide](docs/setup/DEVELOPER_SETUP.md)
- [Architecture Documentation](docs/architecture/ARCHITECTURE.md)
- [REST API Reference](docs/api/API_REFERENCE.md)
- [Database Schema Design](docs/database/SCHEMA_DESIGN.md)
- [Final Project Report](docs/project-report/FINAL_PROJECT_REPORT.md)
- [Mid-Project Review and Demo Notes](docs/project-report/MID_PROJECT_REVIEW_DEMO.md)
- [AI Development Handoff](docs/AI_HANDOFF.md)

## Roadmap

Potential directions for further development include:

- More detailed migration compatibility and impact reports.
- Additional SQL dialect and database engine support.
- More representative workload capture and replay controls.
- Historical migration results and comparison views.
- CI integration for automated migration validation.
- More extensive performance and resource-impact analysis.

These are future possibilities, not claims about currently implemented functionality.

## Contributing

Contributions and suggestions are welcome.

1. Fork the repository.
2. Create a focused feature branch.
3. Make changes with clear, descriptive commits.
4. Run the relevant backend tests and frontend checks.
5. Update documentation when behavior or setup instructions change.
6. Open a pull request describing the change and its validation.

## Project Information

- **Project:** ShadowBase
- **Category:** Database Engineering / Full-Stack Development
- **Organization:** Infotact Solutions
- **Repository:** [github.com/rahul-gami/ShadowBase](https://github.com/rahul-gami/ShadowBase)
- **Primary objective:** Validate database schema migrations in isolated shadow environments before production deployment.

---

<p align="center">
  <strong>Validate earlier. Understand migration risk. Evolve schemas with confidence.</strong>
</p>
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

## Project Architecture

ShadowBase follows a modular architecture that separates frontend, backend services, database infrastructure, migration analysis, and event streaming.

### Frontend Layer

The frontend is developed using React and Vite. It provides an interactive dashboard through which developers can manage shadow environments, execute SQL migrations, monitor replay operations, and view migration analysis reports.

### Backend Layer

The backend is developed using Java and Spring Boot. It handles REST API requests, environment management, migration execution, SQL analysis, traffic replay, and system monitoring.

### Database Layer

PostgreSQL is used as the relational database engine. ShadowBase creates isolated database environments to test schema changes without modifying the original database.

### Infrastructure Layer

Docker is used to manage infrastructure services. Kafka and Debezium provide the foundation for CDC and event-streaming functionality.

## How ShadowBase Works

1. The developer connects or selects the database environment.
2. ShadowBase creates an isolated shadow database.
3. The required database schema is initialized in the shadow environment.
4. The developer submits a proposed SQL migration.
5. The SQL analyzer evaluates the migration statements.
6. Potentially risky or destructive changes are identified.
7. The migration is executed against the isolated shadow database.
8. Simulated database workloads are replayed against the migrated schema.
9. Query results and execution failures are analyzed.
10. Migration metrics and compatibility results are displayed on the dashboard.

## Migration Validation Workflow

ShadowBase is designed to validate database schema changes before they reach production.

The migration validation process focuses on identifying schema incompatibilities, potentially destructive operations, and query failures caused by database changes.

The system evaluates migration statements and their potential impact on existing database workloads.

The isolated environment allows developers to experiment with schema changes without directly affecting production data.

## SQL Risk Analysis

The SQL AST Analyzer uses SQL parsing techniques to inspect migration statements.

It helps identify potentially risky database operations, including:

- Dropping tables
- Dropping columns
- Renaming database objects
- Altering column definitions
- Modifying constraints
- Potentially incompatible schema changes

The analyzer generates warnings that help developers understand the possible impact of proposed migrations.

## Traffic Replay

Traffic replay is used to simulate database workloads against the migrated shadow database.

The replay system helps evaluate whether previously compatible database operations continue to work after schema changes.

It provides useful information about:

- Query execution success
- Query failures
- Schema compatibility
- Replay event statistics
- Migration-related errors

## Change Data Capture

ShadowBase includes CDC infrastructure built around PostgreSQL, Debezium, and Apache Kafka.

Change Data Capture helps capture database changes and publish them as events for downstream processing.

The CDC infrastructure is designed to support event-driven database change monitoring and future workload replication capabilities.

## Environment Management

ShadowBase provides functionality to create and manage isolated shadow database environments.

Each environment is intended to provide a separate workspace for migration validation and SQL execution.

Developers can create temporary database environments, perform migration testing, inspect results, and remove environments when they are no longer required.

## API Overview

The backend exposes REST APIs for interacting with the ShadowBase application.

The API layer supports functionality such as:

- Creating shadow database environments
- Checking system status
- Executing migration-related operations
- Running SQL analysis
- Simulating replay workloads
- Retrieving replay metrics
- Viewing replay events

The frontend communicates with the backend through REST API requests.

## Development Workflow

The project follows a modular development workflow.

- Backend development is handled using Java and Spring Boot.
- Frontend development is handled using React and Vite.
- Database development uses PostgreSQL and Flyway.
- Infrastructure services are managed using Docker.
- Backend dependencies and builds are managed using Maven.
- Git is used for version control and collaboration.

The development environment allows different components to be developed, tested, and integrated independently.

## Testing and Validation

Testing is an important part of the ShadowBase development process.

The project focuses on validating the functionality of backend APIs, database operations, migration execution, and frontend integration.

The isolated shadow database environment helps test migration behavior without risking the original database.

Validation activities include:

- Backend application startup verification
- REST API testing
- Database connectivity testing
- Migration execution testing
- SQL analysis testing
- Replay simulation testing
- Frontend build validation
- Infrastructure health checks

## Security and Safety

ShadowBase follows the principle of isolated migration testing.

The primary objective is to prevent experimental schema changes from directly affecting production databases.

The shadow environment provides a separate database workspace for testing proposed migrations and evaluating their potential impact.

Developers should avoid using sensitive production data in local testing environments unless it has been properly protected and authorized.

## Project Goal

The primary goal of ShadowBase is to reduce the risk of database schema changes by testing migrations in an isolated environment, evaluating their compatibility with existing workloads, and identifying potential failures before production deployment.

ShadowBase follows the concept of safe database evolution through migration validation, workload simulation, and risk analysis.

## Future Scope

Potential future improvements include:

- Advanced migration risk scoring
- Automated migration rollback recommendations
- More realistic production workload replay
- Detailed migration compatibility reports
- Enhanced query performance comparison
- Improved CDC event processing
- Automated migration testing pipelines
- Support for additional database engines
- Historical migration analytics
- Enhanced monitoring and observability

## Installation and Setup

### Prerequisites

Ensure the following tools are installed:

- Java Development Kit (JDK)
- Maven
- Node.js and npm
- Docker Desktop
- PostgreSQL

### Backend Setup

Navigate to the backend directory:

```bash
cd backend
```

Build the backend application:

```bash
mvn clean install
```

Run the Spring Boot application:

```bash
mvn spring-boot:run
```

### Frontend Setup

Navigate to the frontend directory:

```bash
cd frontend
```

Install dependencies:

```bash
npm install
```

Start the development server:

```bash
npm run dev
```

### Infrastructure Setup

Navigate to the Docker infrastructure directory and start the required services using Docker Compose.

```bash
docker compose up -d
```

Docker Compose is used to manage the infrastructure services required for local development and testing.

## Contribution

Contributions, suggestions, bug reports, and feature improvements are welcome.

Developers can contribute by improving backend functionality, frontend interfaces, SQL analysis capabilities, testing workflows, infrastructure configuration, and project documentation.

## License

This project is developed for educational, engineering, and internship purposes.

---

**ShadowBase — Validate database migrations before they become production problems.**



## Configuration and Environment Variables
- Keep environment-specific settings outside source control.
- Use environment variables for credentials and deployment-specific values.
- Never commit database passwords, API tokens, or private keys.
- Verify PostgreSQL connection settings before starting the backend.
- Confirm Docker services are healthy before testing CDC workflows.
## Local Development Checklist
- [ ] Java and Maven are available from the terminal.
- [ ] Node.js and npm are installed.
- [ ] Docker Desktop is running.
- [ ] Required PostgreSQL services are available.
- [ ] Backend configuration points to the intended local database.
- [ ] Frontend API configuration points to the local backend.
## Suggested Validation Sequence
1. Review the files changed in the current Git branch.
2. Build the backend with Maven.
3. Run the backend and inspect its startup logs.
4. Verify database connectivity and schema initialization.
5. Start the frontend development server.
6. Open the dashboard and check the main navigation.
7. Create a disposable shadow environment.
8. Submit a safe test migration in that environment.
9. Review analyzer warnings and migration results.
10. Run replay simulation and inspect its metrics.
11. Check Docker health when testing CDC features.
12. Review browser and backend logs for errors.
## Git Collaboration Guidelines
- Create a feature branch for each focused task.
- Keep commits small and describe each change clearly.
- Pull the latest shared branch before starting new work.
- Review the staged diff before creating a commit.
- Do not commit generated build output or local secrets.
- Run relevant checks before pushing changes.
Example commands:
```bash
git status
git diff
git add README.md
git commit -m "docs: expand ShadowBase README"
git push
```
## Troubleshooting Notes

If the backend does not start, inspect its logs and confirm the configured port is available.

If database connectivity fails, verify the PostgreSQL service, database name, username, and URL.

If the frontend cannot reach the backend, check the API base URL and backend status.

If Docker services are unhealthy, inspect container logs and check for port conflicts.

If CDC events are missing, check connector status, Kafka topics, logical replication settings, and connector configuration.

## Documentation Maintenance

Update this README when setup steps, architecture, or major workflows change.

Keep examples aligned with the current repository structure and tested configuration.

Describe unfinished capabilities as planned or experimental, not production-ready.



## System Requirements

The following system requirements are recommended for running ShadowBase locally:

- Minimum 8 GB RAM for development and testing.
- A multi-core processor for running application services.
- Sufficient disk space for Docker images and database containers.
- A stable local development environment.
- Network access for downloading project dependencies.

## Database Migration Best Practices

- Always validate migrations before production deployment.
- Use isolated environments for experimental schema changes.
- Review destructive SQL statements carefully.
- Maintain consistent database naming conventions.
- Avoid unnecessary changes to existing database structures.
- Test migrations with representative sample data.
- Verify application compatibility after schema updates.
- Keep migration scripts organized and version-controlled.

## Application Monitoring

ShadowBase provides monitoring capabilities to help developers understand application behavior during migration validation.

Monitoring activities include:

- Checking backend application health.
- Observing database environment status.
- Tracking replay execution results.
- Reviewing SQL analysis warnings.
- Monitoring infrastructure container health.
- Inspecting application logs.
- Identifying failed database operations.
- Evaluating migration validation outcomes.

## Error Handling

ShadowBase aims to provide useful information when migration or replay operations fail.

Error handling considerations include:

- Detecting invalid SQL statements.
- Reporting database connection failures.
- Identifying incompatible schema changes.
- Handling unsuccessful query executions.
- Recording replay-related errors.
- Providing meaningful error messages.
- Keeping application logs useful for debugging.

## Deployment Considerations

Before deploying ShadowBase in a shared or production-like environment, consider the following:

- Configure environment-specific database connections.
- Secure database credentials and application secrets.
- Verify container configuration.
- Review application logging settings.
- Validate API endpoints.
- Check resource requirements.
- Configure appropriate network access.
- Perform integration testing before deployment.

## Project Maintenance

Regular maintenance helps keep ShadowBase reliable and easier to extend.

- Keep Java dependencies updated.
- Review frontend package dependencies.
- Maintain Docker configuration files.
- Remove unused development resources.
- Update API documentation when endpoints change.
- Keep database migration scripts organized.
- Review application logs during development.
- Test important workflows after major changes.

## Acknowledgements

ShadowBase is developed as an educational engineering project focused on modern Java development, database migration safety, and full-stack application architecture.

The project brings together several open-source technologies to demonstrate practical approaches to database schema validation and workload simulation.




## Performance and Reliability

ShadowBase is designed to support reliable migration validation through isolated database environments and controlled testing workflows.

- Monitor database response times during migration testing.
- Track successful and failed query executions.
- Review resource consumption during replay operations.
- Validate application behavior after schema modifications.
- Identify unexpected database errors.
- Maintain consistent results across repeated test runs.

## Testing Scenarios

The following scenarios can be used to evaluate the core functionality of ShadowBase:

1. Create a new isolated shadow database environment.
2. Verify that the environment is initialized successfully.
3. Execute a valid SQL migration.
4. Test migration statements containing destructive operations.
5. Verify SQL analyzer warnings.
6. Execute queries against the migrated schema.
7. Simulate replay workloads.
8. Inspect query execution results.
9. Verify error handling for invalid SQL.
10. Confirm that temporary environments can be removed successfully.

## Code Quality and Maintainability

Maintaining clean and understandable code is important for the long-term development of ShadowBase.

- Follow consistent Java naming conventions.
- Keep frontend components modular and reusable.
- Separate business logic from controller classes.
- Use meaningful variable and method names.
- Avoid unnecessary code duplication.
- Document important implementation decisions.
- Keep dependencies organized and updated.
- Review changes before merging them into the main branch.

## Future Development Roadmap

ShadowBase can be extended with additional capabilities to improve migration validation and developer productivity.

- Introduce advanced migration comparison tools.
- Improve replay workload accuracy.
- Add detailed migration execution history.
- Provide downloadable migration reports.
- Enhance dashboard analytics and visualization.
- Improve database compatibility checks.
- Expand automated integration testing.
- Introduce configurable migration validation rules.

## Final Notes

ShadowBase demonstrates how modern backend technologies, database infrastructure, and frontend development can work together to improve database migration safety.

The project focuses on identifying migration risks, validating schema changes, and simulating database workloads before production deployment.

It provides a practical foundation for understanding database schema evolution, SQL analysis, containerized testing, and full-stack application development.

**Project Philosophy:** Test Safely, Analyze Thoroughly, and Deploy Confidently.

## Additional Developer Guidelines

### API Integration
- Keep frontend API calls consistent with backend endpoint definitions.
- Handle unsuccessful HTTP responses gracefully.
- Display clear feedback when an API request cannot be completed.
- Avoid duplicating API request logic across frontend components.
- Keep request and response formats consistent.
- Verify API behavior after changes to backend controllers.

### Database Reliability
- Use transactions for operations that must succeed or fail together.
- Validate database input before executing migration operations.
- Keep schema changes small and easy to review.
- Confirm indexes and constraints after migration execution.
- Use representative test records when validating query behavior.
- Clean up temporary database resources after testing.

### Frontend Usability
- Keep dashboard navigation simple and predictable.
- Use consistent spacing, typography, and component styles.
- Make loading, success, and error states easy to understand.
- Ensure important migration warnings are visually noticeable.
- Check the dashboard at different screen sizes.
- Keep forms and SQL editor controls accessible.

### Logging and Diagnostics
- Include useful context in backend error logs.
- Avoid logging passwords, tokens, or sensitive database values.
- Use logs to trace failed migration and replay operations.
- Check both frontend console output and backend logs.
- Record enough information to reproduce reported issues.
- Remove temporary debug statements before finalizing changes.

### Release Readiness
- Review the complete change list before a release.
- Confirm that required environment variables are documented.
- Run backend tests after significant service changes.
- Run the frontend production build before deployment.
- Verify Docker Compose configuration in a clean environment.
- Document known limitations and experimental features.
- Keep the README aligned with the current implementation.
- Confirm that no local configuration files or secrets are committed.

### Team Handoff
- Assign clear ownership for each development task.
- Share setup instructions with every team member.
- Review pull requests before integrating shared changes.
- Communicate blockers as soon as they are identified.
- Keep task progress visible to the project team.
- Record important technical decisions for future contributors.
- Verify the integrated application after merging team changes.
- Keep development and testing environments consistent.
- Capture reproducible steps when reporting a defect.
- Recheck critical workflows before presenting the project.
- Update contribution notes when the team workflow changes.
- Prefer focused commits that are easy to understand.
- Confirm that documentation examples match actual commands.
- Remove unused resources after completing experiments.
- Review outstanding issues before planning the next release.
- Maintain a clear list of known limitations.
- Validate important changes with another team member.




## Project Goal

The primary goal of ShadowBase is to reduce the risk of database schema changes by testing migrations in an isolated environment, evaluating their compatibility with existing workloads, and identifying potential failures before production deployment.

ShadowBase follows the concept of safe database evolution through migration validation, workload simulation, and risk analysis.

## Future Scope

Potential future improvements include:

- Advanced migration risk scoring
- Automated migration rollback recommendations
- More realistic production workload replay
- Detailed migration compatibility reports
- Enhanced query performance comparison
- Improved CDC event processing
- Automated migration testing pipelines
- Support for additional database engines
- Historical migration analytics
- Enhanced monitoring and observability

## Installation and Setup

### Prerequisites

Ensure the following tools are installed:

- Java Development Kit (JDK)
- Maven
- Node.js and npm
- Docker Desktop
- PostgreSQL

### Backend Setup

Navigate to the backend directory:

```bash
cd backend
```

Build the backend application:

```bash
mvn clean install
```

Run the Spring Boot application:

```bash
mvn spring-boot:run
```

### Frontend Setup

Navigate to the frontend directory:

```bash
cd frontend
```

Install dependencies:

```bash
npm install
```

Start the development server:

```bash
npm run dev
```

### Infrastructure Setup

Navigate to the Docker infrastructure directory and start the required services using Docker Compose.

```bash
docker compose up -d
```

Docker Compose is used to manage the infrastructure services required for local development and testing.

## Contribution

Contributions, suggestions, bug reports, and feature improvements are welcome.

Developers can contribute by improving backend functionality, frontend interfaces, SQL analysis capabilities, testing workflows, infrastructure configuration, and project documentation.

## License

This project is developed for educational, engineering, and internship purposes.

---

**ShadowBase — Validate database migrations before they become production problems.**



## Configuration and Environment Variables
- Keep environment-specific settings outside source control.
- Use environment variables for credentials and deployment-specific values.
- Never commit database passwords, API tokens, or private keys.
- Verify PostgreSQL connection settings before starting the backend.
- Confirm Docker services are healthy before testing CDC workflows.
## Local Development Checklist
- [ ] Java and Maven are available from the terminal.
- [ ] Node.js and npm are installed.
- [ ] Docker Desktop is running.
- [ ] Required PostgreSQL services are available.
- [ ] Backend configuration points to the intended local database.
- [ ] Frontend API configuration points to the local backend.
## Suggested Validation Sequence
1. Review the files changed in the current Git branch.
2. Build the backend with Maven.
3. Run the backend and inspect its startup logs.
4. Verify database connectivity and schema initialization.
5. Start the frontend development server.
6. Open the dashboard and check the main navigation.
7. Create a disposable shadow environment.
8. Submit a safe test migration in that environment.
9. Review analyzer warnings and migration results.
10. Run replay simulation and inspect its metrics.
11. Check Docker health when testing CDC features.
12. Review browser and backend logs for errors.
## Git Collaboration Guidelines
- Create a feature branch for each focused task.
- Keep commits small and describe each change clearly.
- Pull the latest shared branch before starting new work.
- Review the staged diff before creating a commit.
- Do not commit generated build output or local secrets.
- Run relevant checks before pushing changes.
Example commands:
```bash
git status
git diff
git add README.md
git commit -m "docs: expand ShadowBase README"
git push
```
## Troubleshooting Notes

If the backend does not start, inspect its logs and confirm the configured port is available.

If database connectivity fails, verify the PostgreSQL service, database name, username, and URL.

If the frontend cannot reach the backend, check the API base URL and backend status.

If Docker services are unhealthy, inspect container logs and check for port conflicts.

If CDC events are missing, check connector status, Kafka topics, logical replication settings, and connector configuration.
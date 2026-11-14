# ShadowBase Developer Setup & Runbook

## Prerequisites
- **macOS** (Apple Silicon M-series or Intel) or Linux
- **Java 25** (or compatible JDK 21+)
- **Maven 3.9+** (or use included `./mvnw`)
- **Node.js 22+ & npm 10+**
- **Docker Desktop** (Engine 20+ with minimum API 1.40)
- **Local PostgreSQL** (Optional, for backend Spring Boot local database `shadowbase_db`)

---

## 1. Starting Backend
```bash
cd backend
DOCKER_API_VERSION=1.44 ./mvnw spring-boot:run
```
- Server starts on: `http://localhost:8081`
- Actuator Health: `http://localhost:8081/actuator/health`
- Swagger/REST Endpoints: `http://localhost:8081/api/*`

---

## 2. Starting Frontend
```bash
cd frontend
npm install
npm run dev
```
- Vite dev server starts on: `http://localhost:5173`

---

## 3. Running All Tests
```bash
cd backend
DOCKER_API_VERSION=1.44 ./mvnw test
```
Runs:
- `BackendApplicationTests` (Spring Boot context load)
- `EnvironmentServiceTest` (Dynamic Testcontainers lifecycle, schema migration & replay test)
- `SqlAstAnalyzerServiceTest` (JSqlParser AST risk analysis test)

---

## 4. Optional: Running Full Kafka + Debezium CDC Pipeline
```bash
# Start Kafka KRaft + Mock Production Postgres + Debezium Connect
./scripts/start-cdc-pipeline.sh

# Generate transactions on mock production DB
./scripts/generate-source-traffic.sh 10

# Verify messages in Kafka topic
./scripts/verify-kafka-cdc.sh
```

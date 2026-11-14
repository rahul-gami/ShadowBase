# ShadowBase REST API Reference

Base URL: `http://localhost:8081/api`

---

## 1. Environments API (`/environments`)

### Create Shadow Environment
`POST /api/environments`
- **Request Body (optional):**
  ```json
  { "name": "Shadow-DB-Testing" }
  ```
- **Response (201 Created):**
  ```json
  {
    "id": "env-2fbc242a",
    "name": "Shadow-DB-Testing",
    "containerId": "524bf93cfb64...",
    "status": "READY",
    "host": "localhost",
    "port": 49950,
    "databaseName": "shadowbase_shadow",
    "tables": ["user_profiles", "users"]
  }
  ```

### List Active Environments
`GET /api/environments`

### Get Environment by ID
`GET /api/environments/{id}`

### Destroy Environment
`DELETE /api/environments/{id}`
- **Response (200 OK):**
  ```json
  {
    "success": true,
    "id": "env-2fbc242a",
    "message": "Shadow environment successfully destroyed"
  }
  ```

### Execute SQL Query
`POST /api/environments/{id}/execute`
- **Request Body:**
  ```json
  { "sql": "SELECT * FROM users LIMIT 5;" }
  ```

### Apply Schema Migration
`POST /api/environments/{id}/migrate`
- **Request Body:**
  ```json
  { "sql": "ALTER TABLE users ADD COLUMN bio TEXT; DROP TABLE user_profiles;" }
  ```

### AST Risk Analysis
`POST /api/environments/{id}/analyze`
- **Request Body:**
  ```json
  { "sql": "DROP TABLE user_profiles;" }
  ```
- **Response:**
  ```json
  {
    "riskLevel": "CRITICAL",
    "statementsCount": 1,
    "droppedTables": ["user_profiles"],
    "warnings": [
      {
        "severity": "DANGER",
        "title": "Dropping Heavily Queried Table: user_profiles",
        "description": "Table 'user_profiles' is targeted by live production traffic...",
        "recommendation": "Implement an Expand/Contract migration pattern..."
      }
    ]
  }
  ```

---

## 2. Replay & Metrics API (`/replay`)

### Get Current Metrics
`GET /api/replay/metrics?environmentId={id}`

### Get Replay Events Log
`GET /api/replay/events?environmentId={id}&limit=50`

### Simulate Production Traffic
`POST /api/replay/simulate`
- **Request Body:**
  ```json
  {
    "environmentId": "env-2fbc242a",
    "count": 10
  }
  ```

### Reset Metrics
`POST /api/replay/reset?environmentId={id}`

---

## 3. System Status API (`/status`)

### Get Engine Status
`GET /api/status`
- **Response:**
  ```json
  {
    "application": "ShadowBase Backend",
    "status": "UP",
    "activeShadowEnvironments": 1,
    "testcontainersSupported": true,
    "cdcProvider": "Debezium / Kafka CDC",
    "streamReplayer": "Java Stream Replayer API"
  }
  ```

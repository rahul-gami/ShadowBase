#!/usr/bin/env bash
set -euo pipefail

DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
COMPOSE_FILE="$DIR/infrastructure/docker/docker-compose.yml"
CONNECTOR_CONFIG="$DIR/infrastructure/debezium/register-postgres-connector.json"

echo "=== Starting ShadowBase CDC Pipeline (PostgreSQL + Kafka KRaft + Debezium) ==="
docker compose -f "$COMPOSE_FILE" up -d

echo "Waiting for Debezium REST API to be ready on http://localhost:8083..."
until curl -s http://localhost:8083/ > /dev/null; do
    echo "Debezium starting up... waiting 3 seconds"
    sleep 3
done

echo "Registering PostgreSQL Debezium Connector..."
curl -i -X POST -H "Accept:application/json" -H "Content-Type:application/json" \
    http://localhost:8083/connectors/ -d @"$CONNECTOR_CONFIG" || true

echo ""
echo "=== CDC Pipeline Successfully Initialized ==="
echo "Kafka Broker: localhost:9092"
echo "Mock Production DB: localhost:5433 (user: prod_user, db: production_db)"
echo "Debezium Connect: http://localhost:8083/connectors/shadowbase-postgres-connector/status"

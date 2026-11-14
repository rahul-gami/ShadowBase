#!/usr/bin/env bash
set -euo pipefail

COUNT="${1:-5}"
echo "=== Generating $COUNT production database transactions for CDC stream ==="

for ((i=1; i<=COUNT; i++)); do
    USERNAME="prod_user_$(date +%s)_$RANDOM"
    EMAIL="${USERNAME}@enterprise.prod"
    
    echo "[$i/$COUNT] Inserting user $USERNAME into production DB..."
    docker exec -i shadowbase-source-db psql -U prod_user -d production_db -c \
        "INSERT INTO users (username, email, status) VALUES ('$USERNAME', '$EMAIL', 'ACTIVE');"
    
    docker exec -i shadowbase-source-db psql -U prod_user -d production_db -c \
        "INSERT INTO user_profiles (user_id, first_name, last_name, phone, address, bio) 
         SELECT id, 'Live', 'Customer', '+1-555-4321', 'City Center', 'Real-time production stream' 
         FROM users WHERE username = '$USERNAME';"
done

echo "Done! Transactions written to WAL and emitted via Debezium to Kafka."

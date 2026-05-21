#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
docker compose up -d postgres redis rabbitmq
echo "Waiting for dependencies..."
sleep 8
mvn -q spring-boot:run

#!/bin/bash

# Parse mode parameter (default: dev)
MODE=${1:-dev}

# Validate mode
if [ "$MODE" != "dev" ] && [ "$MODE" != "prod" ]; then
    echo "Error: Invalid mode '$MODE'. Use 'dev' or 'prod'."
    echo "Usage: $0 [dev|prod]"
    exit 1
fi

# Detect docker compose command (support both old and new versions)
if docker compose version > /dev/null 2>&1; then
    DOCKER_COMPOSE="docker compose"
elif command -v docker-compose > /dev/null 2>&1; then
    DOCKER_COMPOSE="docker-compose"
else
    echo "Error: Neither 'docker compose' nor 'docker-compose' is available."
    echo "Please install Docker Compose."
    exit 1
fi

# Stop containers with docker compose
echo "Stopping $MODE mode containers with docker compose..."
$DOCKER_COMPOSE -f docker-compose-${MODE}.yaml down

echo ""
echo "Middleware services stopped successfully!"
echo ""
echo "To remove all data, run: $DOCKER_COMPOSE -f docker-compose-${MODE}.yaml down -v"

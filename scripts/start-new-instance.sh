#!/usr/bin/env bash
set -euo pipefail

if [[ ${1:-} == "" ]]; then
  echo "Usage: $0 <batch|scheduler> [port] [profile]"
  echo "Examples:"
  echo "  $0 batch"
  echo "  $0 batch 8083 cluster"
  echo "  $0 scheduler"
  echo "  $0 scheduler 8082 cluster"
  exit 1
fi

SERVICE="$1"
PORT="${2:-}"
PROFILE="${3:-cluster}"

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

case "$SERVICE" in
  batch)
    PORT="${PORT:-8083}"
    MODULE="batch-service"
    ;;
  scheduler)
    PORT="${PORT:-8082}"
    MODULE="scheduler-service"
    ;;
  *)
    echo "Unsupported service: $SERVICE"
    echo "Allowed values: batch, scheduler"
    exit 1
    ;;
esac

echo "Starting $MODULE on port $PORT with profile $PROFILE"
mvn -pl "$MODULE" spring-boot:run \
  -Dspring-boot.run.profiles="$PROFILE" \
  -Dspring-boot.run.arguments="--server.port=$PORT"

#!/usr/bin/env bash
# Runs the Maven build against a throwaway PostgreSQL. Only Docker is required.
# The sources are copied into the container, so the local target/ is left alone.
# Usage: scripts/test.sh [maven args]   (default: verify)
set -euo pipefail
cd "$(dirname "$0")/.."
export MSYS_NO_PATHCONV=1
src="$(pwd -W 2>/dev/null || pwd)"
net="producthub-test-$$"
db="$net-db"

cleanup() {
  docker rm -f "$db" >/dev/null 2>&1 || true
  docker network rm "$net" >/dev/null 2>&1 || true
}
trap cleanup EXIT

docker network create "$net" >/dev/null
docker run -d --name "$db" --network "$net" --network-alias db \
  -e POSTGRES_HOST_AUTH_METHOD=trust -e POSTGRES_DB=products \
  --tmpfs /var/lib/postgresql/data postgres:17-alpine >/dev/null

[ "$#" -gt 0 ] || set -- verify
docker run --rm --network "$net" -v "$src:/src:ro" -v producthub-m2:/root/.m2 \
  -e MAVEN_OPTS=-Xmx384m \
  -e SPRING_DATASOURCE_URL=jdbc:postgresql://db:5432/products \
  -e SPRING_DATASOURCE_USERNAME=postgres \
  maven:3.9-eclipse-temurin-17 bash -c \
  'until (exec 3<>/dev/tcp/db/5432) 2>/dev/null; do sleep 1; done; mkdir /build && cp -r /src/pom.xml /src/src /build && cd /build && exec mvn -B -ntp "$@"' mvn "$@"

# Optional: SCHEMA_DUMP=path keeps the schema the run produced.
if [ -n "${SCHEMA_DUMP:-}" ]; then
  docker exec "$db" pg_dump -U postgres --schema-only --no-owner --no-privileges products > "$SCHEMA_DUMP"
fi

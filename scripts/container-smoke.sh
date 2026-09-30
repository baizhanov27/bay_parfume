#!/usr/bin/env bash
set -euo pipefail
prefix="bay-smoke-${RANDOM}-$$"
certdir=$(mktemp -d)
openssl req -x509 -newkey rsa:2048 -nodes -keyout "$certdir/privkey.pem" -out "$certdir/fullchain.pem" -days 1 -subj /CN=localhost >/dev/null 2>&1
chmod 755 "$certdir"
chmod 644 "$certdir/privkey.pem" "$certdir/fullchain.pem" # ephemeral CI key only
cleanup() { docker rm -f -v "$prefix-frontend" "$prefix-backend" "$prefix-db" >/dev/null 2>&1 || true; docker network rm "$prefix" >/dev/null 2>&1 || true; docker volume rm "$prefix-config" >/dev/null 2>&1 || true; rm -f "$certdir/privkey.pem" "$certdir/fullchain.pem" "$certdir/default.conf"; rmdir "$certdir"; }
trap cleanup EXIT
test "$(docker run --rm --entrypoint id bay-backend-test -u)" = 10001
test "$(docker run --rm --entrypoint id bay-frontend-test -u)" = 101
docker network create "$prefix" >/dev/null
docker run -d --name "$prefix-db" --network "$prefix" -e POSTGRES_PASSWORD=isolated-smoke-password postgres:16-alpine >/dev/null
for i in $(seq 1 60); do docker exec "$prefix-db" pg_isready -h 127.0.0.1 -U postgres && break; sleep 1; done
docker exec "$prefix-db" pg_isready -h 127.0.0.1 -U postgres
docker run -d --name "$prefix-backend" --network "$prefix" --network-alias backend --read-only --cap-drop ALL --security-opt no-new-privileges --tmpfs /tmp \
  -e POSTGRES_HOST="$prefix-db" -e POSTGRES_DB=postgres -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=isolated-smoke-password \
  -e JWT_SECRET="$(openssl rand -hex 48)" -e INITIAL_ADMIN_PASSWORD="$(openssl rand -hex 24)" -e INITIAL_ADMIN_EMAIL=smoke@example.test -e TELEGRAM_LONG_POLLING_ENABLED=false -e APP_SEED_TEST_DATA=false bay-backend-test >/dev/null
for i in $(seq 1 90); do docker exec "$prefix-backend" wget -qO- http://localhost:8081/api/health && break; sleep 2; done
docker exec "$prefix-backend" wget -qO- http://localhost:8081/api/health
# A named volume also works when the Docker daemon is outside the test runner.
cp frontend/nginx.server.conf "$certdir/default.conf"
docker volume create "$prefix-config" >/dev/null
tar -C "$certdir" -cf - fullchain.pem privkey.pem default.conf | docker run --rm -i --user 0 --entrypoint sh -v "$prefix-config:/payload" bay-frontend-test -c 'tar -xf - -C /payload && chmod 755 /payload && chmod 644 /payload/*'
docker run -d --name "$prefix-frontend" --network "$prefix" --read-only --cap-drop ALL --security-opt no-new-privileges --tmpfs /tmp:mode=1777 -v "$prefix-config:/etc/nginx/tls:ro" -v "$prefix-config:/etc/nginx/conf.d:ro" bay-frontend-test >/dev/null
for i in $(seq 1 20); do docker exec "$prefix-frontend" wget -qO- http://127.0.0.1:8080/healthz && break; sleep 1; done
docker exec "$prefix-frontend" wget -qO- http://127.0.0.1:8080/healthz
docker exec "$prefix-frontend" wget --no-check-certificate -qO- https://127.0.0.1:8443/api/health

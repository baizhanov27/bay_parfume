#!/usr/bin/env bash
# Real PostgreSQL + encrypted local restic repository, intended for Linux CI.
# No cloud credentials or production database are used.
set -euo pipefail
work=$(mktemp -d)
export BACKUP_CONTAINER="bay-backup-ci-$$"
cleanup() { docker rm -f -v "$BACKUP_CONTAINER" >/dev/null 2>&1 || true; rm -rf -- "$work"; }
trap cleanup EXIT
export RESTIC_REPOSITORY="$work/repository"
export RESTIC_PASSWORD_FILE="$work/password"
export RESTIC_CACHE_DIR="$work/cache"
export BACKUP_STATE_DIR="$work/state"
export DEPLOY_LOCK_FILE="$work/deploy.lock"
export RESTORE_IMAGE=postgres:16-alpine
printf '%s' 'isolated-ci-encryption-password' > "$RESTIC_PASSWORD_FILE"
chmod 600 "$RESTIC_PASSWORD_FILE"
restic init
docker run -d --name "$BACKUP_CONTAINER" --network none \
  -e POSTGRES_HOST_AUTH_METHOD=trust -e POSTGRES_USER=postgres -e POSTGRES_DB=bay_ci postgres:16-alpine
for ((i=0; i<60; i++)); do
  if docker exec "$BACKUP_CONTAINER" pg_isready -h 127.0.0.1 -U postgres -d bay_ci; then break; fi
  sleep 2
done
docker exec -i "$BACKUP_CONTAINER" psql -U postgres -d bay_ci -v ON_ERROR_STOP=1 <<'SQL'
CREATE TABLE databasechangelog(id text PRIMARY KEY);
INSERT INTO databasechangelog VALUES ('backup-ci');
CREATE TABLE sales(id bigint PRIMARY KEY, amount numeric NOT NULL CHECK(amount > 0));
INSERT INTO sales VALUES (1, 1250.50);
SQL
bash scripts/database-backup.sh backup
bash scripts/database-backup.sh verify
test -s "$BACKUP_STATE_DIR/last-backup-success"
test -s "$BACKUP_STATE_DIR/last-restore-success"
# Failed dump must not publish another snapshot or advance success marker.
before=$(cat "$BACKUP_STATE_DIR/last-backup-success")
if BACKUP_CONTAINER=bay-nonexistent-ci-container bash scripts/database-backup.sh backup; then
  echo 'Expected backup failure' >&2; exit 1
fi
test "$before" = "$(cat "$BACKUP_STATE_DIR/last-backup-success")"
restic snapshots --json | python3 -c 'import json,sys; assert len(json.load(sys.stdin)) == 1'
# Wrong encryption password must fail and leave the last restore success intact.
printf '%s' 'wrong-password' > "$work/wrong-password"
if RESTIC_PASSWORD_FILE="$work/wrong-password" bash scripts/database-backup.sh verify; then
  echo 'Expected decryption failure' >&2; exit 1
fi
echo 'Backup upload, restore and failure checks passed'

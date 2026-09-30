#!/usr/bin/env bash
# Dependencies: Bash, Docker, restic >= 0.16, curl, flock, GNU coreutils.
# Credentials are injected by systemd EnvironmentFile, never sourced as code.
set -euo pipefail
umask 077
action=${1:-backup}
case "$action" in backup|verify) ;; *) echo 'Usage: database-backup.sh backup|verify' >&2; exit 2;; esac
: "${RESTIC_REPOSITORY:?Configure external storage}"
: "${RESTIC_PASSWORD_FILE:?Configure encryption password file}"
test -s "$RESTIC_PASSWORD_FILE"
state=${BACKUP_STATE_DIR:-/var/lib/bay-backup}
container=${BACKUP_CONTAINER:-bay-parfume-postgres}
mkdir -p "$state"
chmod 700 "$state"
exec 8>"$state/job.lock"
flock -w 600 8 || { echo 'Backup/restore job lock timed out' >&2; exit 1; }
# Serialise with production migrations. Restore verification uses an isolated DB,
# but this also prevents competing backup/restore memory use during deployment.
exec 9>"${DEPLOY_LOCK_FILE:-/opt/bay-parfume/deploy.lock}"
flock -w 600 9 || { echo 'Deployment lock timed out' >&2; exit 1; }
work=$(mktemp -d "$state/work.XXXXXXXX")
restore_container=
cleanup() {
  result=$?
  trap - EXIT
  if [[ -n "$restore_container" ]]; then
    docker rm -f -v "$restore_container" >/dev/null 2>&1 || true
  fi
  rm -f -- "$work/database.dump" "$work/snapshots.json"
  rmdir -- "$work" || true
  if (( result != 0 )); then echo "$action FAILED; inspect journal and external monitor" >&2; fi
  exit "$result"
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

heartbeat() {
  local url=$1
  if [[ -n "$url" ]]; then
    [[ "$url" == https://* ]] || { echo 'Heartbeat must use HTTPS' >&2; return 1; }
    # URL may contain a secret; never include it in logs.
    curl --fail --silent --output /dev/null --connect-timeout 10 --max-time 30 --retry 2 "$url"
  fi
}

if [[ "$action" == backup ]]; then
  # pg_dump takes a consistent snapshot while the shop continues to operate.
  # Complete and validate the file BEFORE publishing a restic snapshot.
  docker exec "$container" sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" --format=custom --no-owner --no-acl' > "$work/database.dump"
  test -s "$work/database.dump"
  docker exec -i "$container" pg_restore --list < "$work/database.dump" > /dev/null
  restic backup --host bay-production --tag database --stdin --stdin-filename database.dump < "$work/database.dump"
  date -u +%FT%TZ > "$state/last-backup-success"
  heartbeat "${BACKUP_HEARTBEAT_URL:-}"
  echo 'Encrypted database backup uploaded successfully'
else
  restic check
  # Require a recent snapshot; a successful restoration of an old backup must
  # not hide a broken schedule. Python reads metadata only, never credentials.
  restic snapshots --host bay-production --tag database --latest 1 --json > "$work/snapshots.json"
  snapshot=$(python3 - "$work/snapshots.json" <<'PY'
import datetime, json, sys
with open(sys.argv[1]) as f:
    snapshots = json.load(f)
if len(snapshots) != 1:
    raise SystemExit('Expected one latest database snapshot')
s = snapshots[0]
created = datetime.datetime.fromisoformat(s['time'].replace('Z', '+00:00'))
age = (datetime.datetime.now(datetime.timezone.utc) - created).total_seconds()
if age < -300 or age > 7200:
    raise SystemExit('Latest database backup is not recent (maximum age: 2 hours)')
print(s['id'])
PY
  )
  restic dump "$snapshot" /database.dump > "$work/database.dump"
  test -s "$work/database.dump"
  restore_container="bay-restore-check-$(date +%s)-$$"
  # No host ports, no production network, no production volume.
  docker run -d --name "$restore_container" --network none --memory 384m --cpus 0.5 \
    -e POSTGRES_HOST_AUTH_METHOD=trust -e POSTGRES_DB=restore_check \
    "${RESTORE_IMAGE:-postgres:16-alpine}" > /dev/null
  ready=false
  for ((i=0; i<60; i++)); do
    if docker exec "$restore_container" pg_isready -h 127.0.0.1 -U postgres -d restore_check >/dev/null 2>&1; then ready=true; break; fi
    sleep 2
  done
  [[ "$ready" == true ]] || { echo 'Restore database did not become ready' >&2; exit 1; }
  docker exec -i "$restore_container" pg_restore -U postgres -d restore_check --exit-on-error --single-transaction --no-owner --no-acl < "$work/database.dump"
  # Full restore validates indexes/constraints; read every application table too.
  docker exec -i "$restore_container" psql -X -U postgres -d restore_check -v ON_ERROR_STOP=1 <<'SQL'
DO $$
DECLARE t record;
BEGIN
  IF to_regclass('public.databasechangelog') IS NULL THEN
    RAISE EXCEPTION 'Application migration history missing';
  END IF;
  FOR t IN SELECT tablename FROM pg_tables WHERE schemaname = 'public' LOOP
    EXECUTE format('SELECT count(*) FROM public.%I', t.tablename);
  END LOOP;
END $$;
SQL
  date -u +%FT%TZ > "$state/last-restore-success"
  heartbeat "${RESTORE_HEARTBEAT_URL:-}"
  echo "Restore verified for snapshot $snapshot"
fi

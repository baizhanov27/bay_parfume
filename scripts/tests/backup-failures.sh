#!/usr/bin/env bash
# Fast failure-path tests, no real Docker, cloud or database.
set -euo pipefail
work=$(mktemp -d)
trap 'rm -rf -- "$work"' EXIT
mkdir -p "$work/bin"
export BACKUP_STATE_DIR="$work/state" DEPLOY_LOCK_FILE="$work/deploy.lock"
export RESTIC_REPOSITORY="$work/repo" RESTIC_PASSWORD_FILE="$work/password"
export MOCK_LOG="$work/calls" MOCK_FAILURE=
export BACKUP_HEARTBEAT_URL=
printf 'test' > "$RESTIC_PASSWORD_FILE"
cat > "$work/bin/docker" <<'SH'
#!/usr/bin/env bash
if [[ "$*" == *pg_dump* ]]; then
  [[ "$MOCK_FAILURE" != dump ]] || exit 7
  printf 'fake dump'
else
  cat >/dev/null
  [[ "$MOCK_FAILURE" != archive ]] || exit 8
fi
SH
cat > "$work/bin/restic" <<'SH'
#!/usr/bin/env bash
echo called >> "$MOCK_LOG"
cat >/dev/null
[[ "$MOCK_FAILURE" != upload ]] || exit 9
SH
# This test covers failure ordering, not OS-level lock contention.
printf '#!/usr/bin/env bash\nexit 0\n' > "$work/bin/flock"
chmod +x "$work/bin/docker" "$work/bin/restic" "$work/bin/flock"
export PATH="$work/bin:$PATH"
for mode in dump archive upload; do
  export MOCK_FAILURE=$mode
  : > "$MOCK_LOG"
  if bash scripts/database-backup.sh backup; then echo "Expected $mode failure"; exit 1; fi
  test ! -e "$BACKUP_STATE_DIR/last-backup-success"
  if [[ "$mode" != upload ]]; then test ! -s "$MOCK_LOG"; fi
  test -z "$(find "$BACKUP_STATE_DIR" -name database.dump -print)"
done
export MOCK_FAILURE=
bash scripts/database-backup.sh backup
test -s "$BACKUP_STATE_DIR/last-backup-success"
echo 'PASS: failed dump/validation never uploaded; failed upload never marked successful; temporary dumps cleaned'

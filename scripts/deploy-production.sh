#!/usr/bin/env bash
set -euo pipefail
umask 077
root=/opt/bay-parfume
release=$(pwd -P)
[[ "$release" == "$root"/releases/* ]] || { echo 'Run from a release directory' >&2; exit 1; }
url=${1:?Public HTTPS URL required}
[[ "$url" =~ ^https://[a-zA-Z0-9.-]+(:[0-9]+)?$ ]] || exit 1
test -f "$root/.env.server"
mkdir -p "$root/backups"
exec 9>"$root/deploy.lock"
flock -n 9 || { echo 'Another deployment is running' >&2; exit 1; }
ln -sfn "$root/.env.server" .env.server
compose=(docker compose --project-name bay-parfume --env-file "$root/.env.server" --env-file "$release/images.env" -f "$release/docker-compose.server.yml" -f "$release/docker-compose.release.yml")
"${compose[@]}" config --quiet
"${compose[@]}" pull
"${compose[@]}" up -d --wait --wait-timeout 120 postgres
# Stop writes before the backup; keep the database running.
"${compose[@]}" stop frontend backend
backup="$root/backups/$(basename "$release").dump"
"${compose[@]}" exec -T postgres sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc' > "$backup.partial"
test -s "$backup.partial"
"${compose[@]}" exec -T postgres pg_restore --list < "$backup.partial" > /dev/null
mv "$backup.partial" "$backup"
if ! "${compose[@]}" up -d --no-build --wait --wait-timeout 240; then
  echo "Deployment failed. Database backup: $backup. Review migrations before recovery; no automatic database rollback." >&2
  "${compose[@]}" ps
  exit 1
fi
curl --fail --silent --show-error --retry 5 --retry-all-errors --max-time 20 "$url/api/health"
if test -L "$root/current"; then
  ln -sfn "$(readlink "$root/current")" "$root/previous"
fi
ln -sfn "$release" "$root/current"
echo "Deployed $(basename "$release")"

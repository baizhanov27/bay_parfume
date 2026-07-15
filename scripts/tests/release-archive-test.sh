#!/usr/bin/env bash
set -euo pipefail

REPOSITORY_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
TEMP_ROOT="$(mktemp -d)"
trap 'rm -rf "$TEMP_ROOT"' EXIT

FIXTURE="$TEMP_ROOT/repository"
mkdir -p "$FIXTURE/scripts" "$FIXTURE/frontend"

cp "$REPOSITORY_ROOT/scripts/create-release-archive.sh" "$FIXTURE/scripts/"
cp "$REPOSITORY_ROOT/scripts/verify-release-archive.sh" "$FIXTURE/scripts/"
cp "$REPOSITORY_ROOT/.env.example" "$FIXTURE/.env.example"
cp "$REPOSITORY_ROOT/.env.server.example" "$FIXTURE/.env.server.example"
cp "$REPOSITORY_ROOT/frontend/.env.example" "$FIXTURE/frontend/.env.example"
printf 'release archive fixture\n' > "$FIXTURE/README.md"

cd "$FIXTURE"
git init -q
git config user.name 'Release Archive Test'
git config user.email 'release-archive-test@example.invalid'
git add .
git commit -qm 'create clean fixture'

./scripts/create-release-archive.sh outputs fixture.zip >/dev/null
./scripts/verify-release-archive.sh outputs/fixture.zip >/dev/null

entries="$(unzip -Z1 outputs/fixture.zip)"
printf '%s\n' "$entries" | grep -Fxq 'bay-parfume/.env.example'
printf '%s\n' "$entries" | grep -Fxq 'bay-parfume/.env.server.example'
printf '%s\n' "$entries" | grep -Fxq 'bay-parfume/frontend/.env.example'

printf 'SECRET=value\n' > .env
zip -q outputs/unsafe.zip .env
if ./scripts/verify-release-archive.sh outputs/unsafe.zip >/dev/null 2>&1; then
  echo 'Verifier accepted an archive containing .env' >&2
  exit 1
fi

printf 'dirty\n' >> README.md
if ./scripts/create-release-archive.sh outputs dirty.zip >/dev/null 2>&1; then
  echo 'Archive creator accepted a dirty working tree' >&2
  exit 1
fi

echo 'Release archive tests passed'

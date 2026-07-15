#!/usr/bin/env bash
set -euo pipefail

ARCHIVE_PATH="${1:-}"

fail() {
  echo "ERROR: $*" >&2
  exit 1
}

[[ -n "$ARCHIVE_PATH" ]] || fail "usage: scripts/verify-release-archive.sh <archive.zip>"
[[ -f "$ARCHIVE_PATH" ]] || fail "archive not found: $ARCHIVE_PATH"
command -v unzip >/dev/null 2>&1 || fail "unzip is required"

FORBIDDEN_ENTRY_PATTERN='(^|/)(\.git($|/)|\.idea($|/)|\.vscode($|/)|target($|/)|node_modules($|/)|dist($|/)|\.vite($|/)|outputs($|/)|\.env($|\.)|[^/]*\.patch$|[^/]*\.log$)'
ALLOWED_ENV_PATTERN='(^|/)\.env(\.server)?\.example$|(^|/)frontend/\.env\.example$'

entries="$(unzip -Z1 "$ARCHIVE_PATH")"

forbidden_entries="$({
  printf '%s\n' "$entries" \
    | grep -E "$FORBIDDEN_ENTRY_PATTERN" \
    | grep -Ev "$ALLOWED_ENV_PATTERN"
} || true)"

if [[ -n "$forbidden_entries" ]]; then
  echo "Forbidden entries found in release archive:" >&2
  printf '%s\n' "$forbidden_entries" >&2
  exit 1
fi

for required in \
  'bay-parfume/.env.example' \
  'bay-parfume/.env.server.example' \
  'bay-parfume/frontend/.env.example'; do
  printf '%s\n' "$entries" | grep -Fxq "$required" \
    || fail "required example configuration is missing: $required"
done

echo "Release archive verification passed: $ARCHIVE_PATH"

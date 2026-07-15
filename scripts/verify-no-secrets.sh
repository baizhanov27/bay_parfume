#!/usr/bin/env bash
set -euo pipefail

fail() {
  echo "ERROR: $*" >&2
  exit 1
}

command -v git >/dev/null 2>&1 || fail "git is required"
git rev-parse --is-inside-work-tree >/dev/null 2>&1 || fail "run from the repository"

for forbidden in .env .env.server frontend/.env; do
  if git ls-files --error-unmatch "$forbidden" >/dev/null 2>&1; then
    fail "tracked secret-bearing environment file: $forbidden"
  fi
done

tracked_files="$(git ls-files -z | xargs -0 grep -Il . || true)"
if [[ -n "$tracked_files" ]]; then
  telegram_tokens="$(printf '%s\n' "$tracked_files" | xargs grep -EnH '[0-9]{8,12}:AA[A-Za-z0-9_-]{30,}' || true)"
  private_keys="$(printf '%s\n' "$tracked_files" | xargs grep -EnH -- '-----BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY-----' || true)"
  if [[ -n "$telegram_tokens" || -n "$private_keys" ]]; then
    [[ -z "$telegram_tokens" ]] || printf '%s\n' "$telegram_tokens" >&2
    [[ -z "$private_keys" ]] || printf '%s\n' "$private_keys" >&2
    fail "probable secret found in tracked files"
  fi
fi

echo "Tracked-file secret verification passed"

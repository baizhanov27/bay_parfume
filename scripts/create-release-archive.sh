#!/usr/bin/env bash
set -euo pipefail

OUTPUT_DIR="${1:-outputs}"
ARCHIVE_NAME="${2:-bay-parfume-release.zip}"

fail() {
  echo "ERROR: $*" >&2
  exit 1
}

command -v git >/dev/null 2>&1 || fail "git is required"
command -v unzip >/dev/null 2>&1 || fail "unzip is required for archive verification"

git rev-parse --is-inside-work-tree >/dev/null 2>&1 \
  || fail "run this script from inside the BAY Parfume git repository"

REPOSITORY_ROOT="$(git rev-parse --show-toplevel)"
cd "$REPOSITORY_ROOT"

if [[ -n "$(git status --porcelain)" ]]; then
  fail "working tree is not clean. Commit or stash changes before creating a release archive"
fi

mkdir -p "$OUTPUT_DIR"
OUTPUT_PATH="$OUTPUT_DIR/$ARCHIVE_NAME"
rm -f "$OUTPUT_PATH"

"$REPOSITORY_ROOT/scripts/verify-no-secrets.sh"

git archive \
  --format=zip \
  --output="$OUTPUT_PATH" \
  --prefix="bay-parfume/" \
  HEAD

"$REPOSITORY_ROOT/scripts/verify-release-archive.sh" "$OUTPUT_PATH"

echo "Created verified release archive: $OUTPUT_PATH"

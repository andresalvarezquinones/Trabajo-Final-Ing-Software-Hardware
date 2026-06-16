#!/usr/bin/env bash
# pre-commit hook: auto-fix frontend formatting with Prettier
# Only runs if there are staged files in the frontend.
set -e

REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$REPO_ROOT"

# Get staged frontend files
STAGED_FRONTEND=$(git diff --cached --name-only --diff-filter=ACM | grep "^frontend/dashboard/" || true)

if [ -z "$STAGED_FRONTEND" ]; then
  echo "  → No staged frontend files — skipping frontend checks."
  exit 0
fi

echo "  → Staged frontend files:"
echo "$STAGED_FRONTEND" | sed 's/^/     /'

cd "$REPO_ROOT/frontend/dashboard"

# Pass only staged files to Prettier (strip prefix)
STAGED_FILES=$(echo "$STAGED_FRONTEND" | sed 's|^frontend/dashboard/||')
echo "  → Auto-fixing frontend formatting with Prettier..."
npx prettier --write $STAGED_FILES

# Re-stage any modified files in the frontend so formatting changes are included in the commit
cd "$REPO_ROOT"
MODIFIED_FRONTEND=$(git diff --name-only --diff-filter=M | grep "^frontend/dashboard/" || true)
if [ -n "$MODIFIED_FRONTEND" ]; then
  echo "  → Re-staging modified frontend file(s)..."
  echo "$MODIFIED_FRONTEND" | xargs git add
fi

echo "  → Frontend formatting fixed"

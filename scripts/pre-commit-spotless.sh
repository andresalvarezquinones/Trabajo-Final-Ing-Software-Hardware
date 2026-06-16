#!/usr/bin/env bash
# pre-commit hook: auto-fix Java formatting (Spotless) + detect bugs (SpotBugs)
# Only runs if there are staged Java files in the backend.
set -e

REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$REPO_ROOT"

# Get staged Java files in backend
STAGED_JAVA=$(git diff --cached --name-only --diff-filter=ACM | grep "^backend/.*\.java$" || true)

if [ -z "$STAGED_JAVA" ]; then
  echo "  → No staged Java files — skipping backend checks."
  exit 0
fi

echo "  → Staged Java files:"
echo "$STAGED_JAVA" | sed 's/^/     /'

cd "$REPO_ROOT/backend"

echo "  → Auto-fixing Java formatting with Spotless..."
./gradlew spotlessApply

# Re-stage any Java files that Spotless modified so the formatting changes are included in the commit
cd "$REPO_ROOT"
MODIFIED_JAVA=$(git diff --name-only --diff-filter=M | grep "^backend/.*\.java$" || true)
if [ -n "$MODIFIED_JAVA" ]; then
  echo "  → Re-staging modified Java file(s)..."
  echo "$MODIFIED_JAVA" | xargs git add
fi

echo "  → Running SpotBugs analysis..."
cd "$REPO_ROOT/backend"
./gradlew spotbugsMain

echo "  → All backend checks passed"

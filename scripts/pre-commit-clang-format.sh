#!/usr/bin/env bash
# pre-commit hook: auto-fix firmware formatting with clang-format
# Only runs if there are staged C++ files in the firmware.
set -e

REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$REPO_ROOT"

# Get staged C++ files in firmware
STAGED_FIRMWARE=$(git diff --cached --name-only --diff-filter=ACM | grep "^firmware/esp32/.*\.\(cpp\|hpp\|h\)$" || true)

if [ -z "$STAGED_FIRMWARE" ]; then
  echo "  → No staged firmware C++ files — skipping firmware checks."
  exit 0
fi

echo "  → Staged firmware files:"
echo "$STAGED_FIRMWARE" | sed 's/^/     /'

cd "$REPO_ROOT/firmware/esp32"

echo "  → Auto-fixing firmware formatting with clang-format..."

# Process only staged files (strip prefix)
echo "$STAGED_FIRMWARE" | sed 's|^firmware/esp32/||' | while IFS= read -r f; do
    if [ -f "$f" ]; then
        clang-format --style=file -i "$f"
    fi
done

# Re-stage any modified files in the firmware so formatting changes are included in the commit
cd "$REPO_ROOT"
MODIFIED_FIRMWARE=$(git diff --name-only --diff-filter=M | grep "^firmware/esp32/" || true)
if [ -n "$MODIFIED_FIRMWARE" ]; then
  echo "  → Re-staging modified firmware file(s)..."
  echo "$MODIFIED_FIRMWARE" | xargs git add
fi

echo "  → Firmware formatting fixed"

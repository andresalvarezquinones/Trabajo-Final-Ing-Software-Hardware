#!/usr/bin/env bash
# pre-push hook: run tests only for modules affected by the commits being pushed
# Receives Git push info via stdin: <local_ref> <local_sha> <remote_ref> <remote_sha>
set -e

REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd)"

echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "  🧪 Pre-push: running tests for affected modules"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"

# Gather all changed files across all refs being pushed
CHANGED_FILES=""
while read local_ref local_sha remote_ref remote_sha; do
    if [ "$local_sha" = "0000000000000000000000000000000000000000" ]; then
        # Deleting a remote branch — skip
        continue
    fi
    if [ "$remote_sha" = "0000000000000000000000000000000000000000" ]; then
        # New branch — diff from the merge-base with origin/main
        base=$(git merge-base origin/main $local_sha 2>/dev/null || true)
        if [ -z "$base" ]; then
            base=$(git rev-list --max-parents=0 $local_sha 2>/dev/null || true)
        fi
        if [ -n "$base" ]; then
            files=$(git diff --name-only "$base" "$local_sha" 2>/dev/null || true)
        else
            files=$(git diff --name-only "$local_sha" 2>/dev/null || true)
        fi
    else
        # Existing branch — diff between remote tip and local tip
        files=$(git diff --name-only "$remote_sha" "$local_sha" 2>/dev/null || true)
    fi
    CHANGED_FILES="$CHANGED_FILES
$files"
done

# Detect which modules are affected
AFFECTED_BACKEND=$(echo "$CHANGED_FILES" | grep "^backend/" || true)
AFFECTED_FRONTEND=$(echo "$CHANGED_FILES" | grep "^frontend/" || true)
AFFECTED_FIRMWARE=$(echo "$CHANGED_FILES" | grep "^firmware/" || true)

if [ -z "$AFFECTED_BACKEND" ] && [ -z "$AFFECTED_FRONTEND" ] && [ -z "$AFFECTED_FIRMWARE" ]; then
    echo ""
    echo "  → No backend/frontend/firmware files changed. Skipping tests."
    echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
    exit 0
fi

# ═══════════════════════════════════════════════════════════════
# BACKEND
# ═══════════════════════════════════════════════════════════════
if [ -n "$AFFECTED_BACKEND" ]; then
    echo ""
    echo "📦 [Backend] Changes detected — running tests..."
    cd "$REPO_ROOT/backend"
    ./gradlew test
    echo "✅ Backend tests passed"
fi

# ═══════════════════════════════════════════════════════════════
# FRONTEND
# ═══════════════════════════════════════════════════════════════
if [ -n "$AFFECTED_FRONTEND" ]; then
    echo ""
    echo "🎨 [Frontend] Changes detected — running checks..."
    cd "$REPO_ROOT/frontend/dashboard"

    if [ ! -d "node_modules" ]; then
        echo ""
        echo "  ❌ node_modules not found."
        echo "     You have frontend changes but dependencies are missing."
        echo "     Run: cd frontend/dashboard && npm install"
        exit 1
    fi

    echo "  → npm run lint"
    npm run lint

    echo "  → npm run build"
    npm run build

    echo "✅ Frontend checks passed"
fi

# ═══════════════════════════════════════════════════════════════
# FIRMWARE
# ═══════════════════════════════════════════════════════════════
if [ -n "$AFFECTED_FIRMWARE" ]; then
    echo ""
    echo "📟 [Firmware] Changes detected — running tests..."

    if ! command -v pio &>/dev/null; then
        echo ""
        echo "  ❌ PlatformIO (pio) not found."
        echo "     You have firmware changes but PlatformIO is not installed."
        echo "     Install it with: pip install platformio"
        exit 1
    fi

    cd "$REPO_ROOT/firmware/esp32"
    pio test -e native_test
    echo "✅ Firmware tests passed"
fi

echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "  ✅ All affected module checks passed. Push permitted."
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo ""

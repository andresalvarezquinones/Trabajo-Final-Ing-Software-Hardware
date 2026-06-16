#!/usr/bin/env bash
# commit-msg hook: validate commit message format per docs/commit-convention.md
# Receives the commit message file path as the first argument.
set -e

MSG_FILE="$1"
MSG=$(cat "$MSG_FILE")

# 1. Check Jira key presence (e.g., DN-42)
if ! echo "$MSG" | grep -qE '^DN-[0-9]+'; then
    echo ""
    echo "  ERROR: Commit message must include a Jira key 'DN-XXX' (e.g., DN-42)"
    echo ""
    echo "  Expected format:"
    echo "    DN-42"
    echo "    feat(backend): add user authentication"
    echo ""
    exit 1
fi

# 2. Check conventional commit line
# Matches: type(scope): description  OR  type: description
# Valid types: feat, fix, docs, refactor, test, chore, style, perf
# Valid scopes: firmware, backend, frontend, db, docs, infra, api
CONV_LINE=$(echo "$MSG" | grep -E '^(feat|fix|docs|refactor|test|chore|style|perf)(\((firmware|backend|frontend|db|docs|infra|api)\))?: [a-z].+[^.]$' || true)

if [ -z "$CONV_LINE" ]; then
    echo ""
    echo "  ERROR: Commit message must contain a valid conventional commit line."
    echo ""
    echo "  Expected format:"
    echo "    DN-XXX"
    echo "    type(scope): description"
    echo ""
    echo "  Valid types:   feat, fix, docs, refactor, test, chore, style, perf"
    echo "  Valid scopes:  firmware, backend, frontend, db, docs, infra, api"
    echo ""
    echo "  Description rules:"
    echo "    - Must start with a lowercase letter"
    echo "    - Must NOT end with a period"
    echo "    - Use imperative present tense (e.g., 'add', 'fix', 'update')"
    echo ""
    exit 1
fi

echo "  → Commit message format OK"

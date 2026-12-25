#!/usr/bin/env bash
# Runs Gradle in CI and, when it fails, says why on the run's own page: compiler errors, failed tests and lint findings, not only "exit code 1".
#   scripts/ci-gradle.sh [-C folder] tasks...
set -uo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"; dir="$root"; if [ "${1:-}" = -C ]; then dir="$root/$2"; shift 2; fi
cd "$dir"; log="$(mktemp)"; "$root/gradlew" "$@" 2>&1 | tee "$log"; code=${PIPESTATUS[0]}
if [ "$code" != 0 ] && [ -n "${GITHUB_ACTIONS:-}" ]; then
  why="$(grep -E '^e: |^error: |error: |FAILED$|Error:|Exception:|ld: |What went wrong|^ *> (A |Could|Cannot|Compil|Execution|Failed)|Could not' -A1 "$log" | grep -vE '^--$|^$|UP-TO-DATE' | awk '!seen[$0]++' | head -60 | cut -c1-400)"
  [ -n "$why" ] || why="$(tail -40 "$log")"
  echo "::error title=$(echo "$*" | cut -c1-60)::$(printf '%s' "$why" | sed 's/%/%25/g' | sed ':a;N;$!ba;s/\n/%0A/g')"
fi
exit "$code"

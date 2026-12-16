#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
: "${KOTLINC:=kotlinc}"
if ! command -v "$KOTLINC" >/dev/null 2>&1; then
    printf 'Kotlin compiler not found. Install Kotlin 2.0.0 or set KOTLINC.\n' >&2
    exit 127
fi

work="$(mktemp -d)"
trap 'rm -f "$work/focus-timer-tests.jar"; rmdir "$work"' EXIT
"$KOTLINC" \
    "$root/app/src/main/java/com/ducvuathuduc/picofocusroom/FocusTimer.kt" \
    "$root/tests/FocusTimerRegression.kt" \
    -include-runtime -d "$work/focus-timer-tests.jar"
java -jar "$work/focus-timer-tests.jar"

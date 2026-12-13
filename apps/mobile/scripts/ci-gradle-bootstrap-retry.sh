#!/usr/bin/env bash
# A runner may briefly fail to resolve an official pinned Kotlin plugin marker
# before running a task. Retry that bootstrap failure only; tests, lint and
# compilation failures always fail the job immediately.
set -euo pipefail
[ "$#" -gt 0 ] || { echo "usage: $0 gradle [arguments...]" >&2; exit 64; }
log="$(mktemp)"
trap 'rm -f -- "$log"' EXIT
refresh=()
for attempt in 1 2 3; do
    set +e
    "$@" "${refresh[@]}" 2>&1 | tee "$log"
    result=("${PIPESTATUS[@]}")
    set -e
    if [ "${result[1]}" -ne 0 ]; then exit "${result[1]}"; fi
    if [ "${result[0]}" -eq 0 ]; then exit 0; fi
    if [ "$attempt" -eq 3 ] ||
       ! grep -Eq 'could not resolve plugin artifact .org\.jetbrains\.kotlin[.]plugin[.](compose|serialization):' "$log" ||
       grep -Eq '^> Task ' "$log"; then
        exit "${result[0]}"
    fi
    printf 'Official Kotlin plugin bootstrap unavailable (attempt %s/3); repeating the same checks with dependency refresh.\n' "$attempt" >&2
    sleep "$((attempt * 12))"
    refresh=(--refresh-dependencies)
done

#!/usr/bin/env bash
# Retry only diagnosed official dependency retrieval before Gradle starts any task.
# Never retry a compiler, lint, test, or instrumentation failure here.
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
    if [ "$attempt" -eq 3 ] || grep -Eq '^> Task ' "$log"; then
        exit "${result[0]}"
    fi
    if grep -Eq "Could not (GET|HEAD) 'https://repo[.]maven[.]apache[.]org/maven2/[^']+'[.] Received status code 429 from server:" "$log"; then
        wait=$((attempt * 30))
        printf 'Official Maven Central limited the dependency download (attempt %s/3); repeating the same checks after %ss.\n' "$attempt" "$wait" >&2
        # Keep valid cached dependencies so the second request does not trigger a new full refresh.
        refresh=()
    elif grep -Eq 'could not resolve plugin artifact .org\.jetbrains\.kotlin[.]plugin[.](compose|serialization):' "$log"; then
        wait=$((attempt * 12))
        printf 'Official Kotlin plugin bootstrap unavailable (attempt %s/3); repeating the same checks with dependency refresh.\n' "$attempt" >&2
        refresh=(--refresh-dependencies)
    else
        exit "${result[0]}"
    fi
    sleep "$wait"
done

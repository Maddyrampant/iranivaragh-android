#!/usr/bin/env bash
set -euo pipefail
api=${1:-}
sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:?Android SDK is required}}
sdkmanager="$sdk/cmdline-tools/latest/bin/sdkmanager"
test -x "$sdkmanager"
packages=("platform-tools" "platforms;android-37.2" "build-tools;37.0.0")
if [[ -n "$api" ]]; then
  [[ "$api" == 34 || "$api" == 36 ]]
  packages+=("emulator" "system-images;android-$api;google_apis;x86_64")
fi
# sdkmanager consumes a finite number of input lines; do not treat yes's SIGPIPE as a failed licence check.
(set +o pipefail; yes | "$sdkmanager" --sdk_root="$sdk" --licenses)
# SDK packages and license checks never change between attempts.
log="$(mktemp)"
trap 'rm -f -- "$log"' EXIT
for attempt in 1 2 3; do
    set +e
    "$sdkmanager" --sdk_root="$sdk" "${packages[@]}" 2>&1 | tee "$log"
    result=("${PIPESTATUS[@]}")
    set -e
    if [ "${result[1]}" -ne 0 ]; then exit "${result[1]}"; fi
    if [ "${result[0]}" -eq 0 ]; then exit 0; fi
    if [ "$attempt" -eq 3 ] ||
       ! grep -Eq 'An error occurred while preparing SDK package .*: ((Connection|Read) timed out|HTTP response code: 429)' "$log"; then
        exit "${result[0]}"
    fi
    printf 'Android SDK download was interrupted (attempt %s/3); repeating the same package installation.\n' "$attempt" >&2
    sleep "$((attempt * 20))"
done

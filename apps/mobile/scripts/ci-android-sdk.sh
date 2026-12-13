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
"$sdkmanager" --sdk_root="$sdk" "${packages[@]}"

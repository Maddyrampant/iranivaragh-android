#!/usr/bin/env bash
set -euo pipefail
api=${1:?device API is required}
[[ "$api" == 34 || "$api" == 36 ]]
sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:?Android SDK is required}}
adb="$sdk/platform-tools/adb"
emu="$sdk/emulator/emulator"
avd="$sdk/cmdline-tools/latest/bin/avdmanager"
test -c /dev/kvm
sudo chmod a+rw /dev/kvm
test -r /dev/kvm && test -w /dev/kvm
mkdir -p build/ci
export ANDROID_AVD_HOME="$(mktemp -d "$RUNNER_TEMP/iraniyaragh-avd.XXXXXX")"
name="iraniyaragh_ci_$api"
printf 'no\n' | "$avd" create avd --name "$name" --package "system-images;android-$api;google_apis;x86_64" --device pixel
"$emu" -avd "$name" -port 5554 -no-window -no-snapshot -no-boot-anim -no-audio -gpu swiftshader_indirect \
  -accel on -cores 2 -memory 2048 >build/ci/emulator.log 2>&1 &
pid=$!
serial=emulator-5554
cleanup() { "$adb" -s "$serial" emu kill >/dev/null 2>&1 || true; kill "$pid" >/dev/null 2>&1 || true; }
trap cleanup EXIT
for _ in $(seq 1 90); do
  if [[ "$(timeout 5 "$adb" -s "$serial" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)" == 1 ]]; then break; fi
  kill -0 "$pid"
  sleep 3
done
[[ "$(timeout 10 "$adb" -s "$serial" shell getprop sys.boot_completed | tr -d '\r')" == 1 ]]
"$adb" -s "$serial" shell input keyevent 82
for key in window_animation_scale transition_animation_scale animator_duration_scale; do
  "$adb" -s "$serial" shell settings put global "$key" 0
done
export ANDROID_SERIAL="$serial"
# Never contact production accounts, send OTP, place an order or enable the production login route.
bash scripts/ci-gradle-bootstrap-retry.sh ./gradlew --no-daemon --stacktrace --max-workers=3 -PapiBaseUrl=http://10.0.2.2:4000/api/v1/ :app:connectedDebugAndroidTest
python3 scripts/ci-verify-android.py device

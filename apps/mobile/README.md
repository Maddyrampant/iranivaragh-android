# Iraniyaragh Mobile (native Android)

The customer app is **native Kotlin + Jetpack Compose**, not React Native/Expo (the earlier proposal in this file is superseded). It consumes the verified `/api/v1` contracts of `apps/api`; it is not a WebView or PWA and does not duplicate backend commerce logic.

See:

- `docs/mobile/ARCHITECTURE.md` — module graph, stack and security decisions.
- `docs/mobile/API_PARITY.md` — verified backend-to-app feature matrix and contract gaps.
- `docs/mobile/EXECUTION.md` — verified base SHA, phase status, commands, results and blockers.
- `docs/mobile/RELEASE_CHECKLIST.md` — release and distribution gates.
- `apps/mobile/AGENTS.md` — scoped agent rules.

Build from this directory:

```sh
./gradlew --no-daemon test lint assembleDebug
```

The Android SDK path is read from `local.properties` or `ANDROID_HOME`/`ANDROID_SDK_ROOT`; `local.properties` is intentionally not committed.

# Release checklist (native Android)

Nothing here authorizes publishing, deployment or enabling production payments.

Phase 6 static/release verification and functional emulator instrumentation are complete. Physical-device macrobenchmark/Baseline Profile, App Links publication, store checks, OWASP dependency scan and live-payment acceptance remain open. See `docs/mobile/EXECUTION.md`.

## Build integrity

- [x] Branch from current `origin/main`; verified HEAD and `origin/main` SHA `69dab62a789dcfe60b816e22833ee2ba000e7360`.
- [x] `GRADLE_USER_HOME=/tmp/opencode/gradle-home ./gradlew --no-daemon clean test lint assembleDebug assembleRelease bundleRelease` passes with real logs; no tests disabled; 65 unit tests, 0 skipped/failures/errors.
- [x] Post-redesign `GRADLE_USER_HOME=/tmp/opencode/gradle-home ./gradlew --no-daemon test lint assembleDebug assembleRelease bundleRelease` passes; 17 unit XML files, 76 tests, 0 skipped/failures/errors; logs and checksums recorded in `docs/mobile/EXECUTION.md`.
- [x] Post-scale `GRADLE_USER_HOME=/tmp/opencode/gradle-home ./gradlew --no-daemon test lint assembleDebug assembleRelease bundleRelease archiveReleaseMapping` passes; 17 unit XML files, 76 tests, 0 skipped/failures/errors; connected instrumentation passes with 7 tests, 0 failures; current checksums recorded in `docs/mobile/EXECUTION.md`.
- [x] Post image/carousel pass full verification passes with the cached Gradle 9.6.0 binary; 18 unit XML files, 82 tests, 0 skipped/failures/errors; connected instrumentation passes with 7 tests, 0 failures; new checksums recorded in `docs/mobile/EXECUTION.md`.
- [x] Post idempotent-GET-retry pass full verification passes: 18 unit XML files, 85 tests, 0 skipped/failures/errors; connected instrumentation passes with 7 tests, 0 failures; final checksums recorded in `docs/mobile/EXECUTION.md`.
- [x] Post professional-UI pass full verification passes: 18 unit XML files, 85 tests, 0 skipped/failures/errors; connected instrumentation passes with 7 tests, 0 failures after one cold-boot flake; current checksums recorded in `docs/mobile/EXECUTION.md`.
- [x] `bundleRelease` produces an AAB; debug APK, release APK, AAB, mapping archive and androidTest APK checksums recorded in execution log.
- [x] Android library modules package `AndroidJUnitRunner`; Gradle/Kotlin memory and worker caps prevent RAM spikes; functional `connectedAndroidTest` passes on emulator with 7 tests and 0 failures.
- [x] R8 rules verified after adding required Error Prone annotation `-dontwarn` rules; no release API key or signing secret in git.
- [ ] Generated Baseline Profile artifact absent; ProfileInstaller dependency plus macrobenchmark harness verified as the equivalent performance work.
- [x] Signing uses external keystore/CI properties; local `app-release-unsigned.apk` confirms no committed signing secret.

## Contract and commerce safety

- [x] Read-only `apps/api/openapi.json` authoritative contract verified by API drift test; native auth remains disabled in the deployed contract.
- [x] No backend, shared-contract or OpenAPI file was changed; Android operations are derived from the authoritative contract.
- [x] All money is integer IRR (`BigInteger`/string), toman conversion display-only; no floating-point financial math.
- [x] Idempotency keys are durable per ambiguous operation and never regenerated on retry.
- [ ] Payment status is verified only via backend; static/unit and functional UI instrumentation pass, but cancellation/callback/process-death/reconciliation instrumentation remains incomplete.
- [x] Zarinpal stays `disabled` until the controlled acceptance and reconciliation gates in `docs/CUSTOMER_CHECKOUT_READINESS.md` pass with evidence.

## Security and privacy

- [x] Static checks pass for `usesCleartextTraffic=false`, no certificate-validation bypass and reviewed network security config.
- [x] No credentials in git; Keystore-backed refresh storage and in-memory access tokens verified by static checks/tests.
- [ ] Customer realm never yields staff permissions and revocation/logout-all/session list remain blocked because native auth is not deployed in this contract.
- [ ] No SMS read permission is requested; deep-link placeholders exist, but App Links are blocked by the `assetlinks.json` 404.
- [ ] MASVS static notes recorded in `docs/mobile/EXECUTION.md`; OWASP dependency check not run. Android Lint is clean.

## UX and distribution

- [x] Persian-first RTL and 200% text/error-row accessibility are verified by instrumented `AccessibilityContractTest` on emulator; manual TalkBack and physical-device verification remain open.
- [x] Emulator instrumentation covers skeleton/empty/retry states and legal links; fresh post-redesign UI dumps confirm Home/Shop/Search content, partial-content retry and no loading/error-only screen; post-scale MCP runs confirm Home/Shop/Search/Catalog/Product content, one top-bar brand per screen, visible prices after scrolling, and clean product HTML line breaks; foldable/tablet layouts and predictive back remain unverified.
- [x] Raw `AsyncImage` and manual horizontal-scroll rows were replaced by shared `RemoteImage`/`CarouselRow`/`SelectablePillRow` components across Home, Shop, Search, Catalog, Product, legal links and blog; image URL tests were added. Idempotent GET retry hardening was added, and final MCP fresh-install Home showed real content with no error/loading text; Shop can still show an honest partial notice when production TLS endpoints fail. No image-component error or app-level logcat error was observed. Visual screenshot inspection and sustained live-content verification remain open.
- [x] Professional UI pass removed the persistent legal bar, reduced bottom navigation to 5 semantic destinations, added status-bar inset/contextual top-bar actions, made back/RTL icons correct, and unified secondary screens on the shared scale/components. MCP confirmed the new shell/menu, banner CTAs, stock badges, gallery counter and no app-level error; manual visual sign-off and foldable/tablet checks remain open.
- [ ] Adaptive launcher icon and splash sources exist but were not visually verified; privacy policy and disclosures are linked and tests pass.
- [ ] Direct APK, Cafe Bazaar and Myket requirements not checked; Google Play target API policy must be rechecked at release time (API 36 minimum as of 2026-08-31, API 37 from 2027-08 per published roadmap).
- [x] No publish/deploy without explicit authorization and acceptance evidence.

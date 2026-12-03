# Native Android architecture

## Decision

`apps/mobile/README.md` previously proposed React Native + Expo. That proposal is **superseded**: the customer app is native Kotlin + Jetpack Compose (Material 3), Gradle Kotlin DSL, Hilt, Coroutines/Flow, Retrofit/OkHttp, kotlinx.serialization, Room, DataStore, Paging 3, Coil and WorkManager. It is not a WebView, PWA or website wrapper. The NestJS API in `apps/api` remains the single source of truth; no backend logic is duplicated in the app.

## Module graph

```
app -> feature:* -> core:{designsystem,ui,model,common,network,database,datastore,security}
core:network -> core:{model,common,database,datastore}
core:database -> core:model
core:datastore -> core:common
core:security -> core:{common,datastore}
core:ui -> core:{designsystem,model,common}
core:designsystem -> core:common
core:model -> core:common
core:testing (test-only fixtures/fakes)
```

Dependencies point downward only. No module depends on `app`; no cycles. Features never call Retrofit or Room directly: repositories in `core:network`/`core:database` are injected into state holders.

## Data flow

Immutable `UiState` + `UiIntent`/events in each ViewModel, collected with `repeatOnLifecycle(STARTED)`. Repository methods return a typed `AppResult<T>` (`Success`, `ApiError`, `Offline`, `Unknown`). Domain models use `Long`/`BigInteger`-safe string money in IRR; toman conversion is display-only. All state is saved across process death via Navigation 3 entry-scoped `SavedStateHandle` or rememberSaveable where appropriate.

## Networking contract

Base URL is an environment-configured `https://<host>/api/v1/` (verified production origin: `https://iraniyaragh.com/api/v1`, `infrastructure/docker/.env.staging.example:74`). Envelopes are `{data, meta?}` / `{code, message, requestId, statusCode, details?}` (`packages/contracts/src/api.ts:154-165`). Public catalog revalidation uses strong ETag + `If-None-Match` + 304 (`apps/api/src/modules/catalog/public-catalog-cache.interceptor.ts`). Authenticated responses are `no-store` (`.../private-api-cache.middleware.ts`). Rate limits, request IDs and stable error codes are surfaced as typed failures; retries are bounded with exponential backoff and never replay ambiguous commerce commands with a new key.

## Security boundary

Native customer authentication is **not available** on verified `origin/main`: `AuthClient` only allows `CUSTOMER_WEB | ADMIN_WEB` (`packages/contracts/src/auth.ts:3`) and `docs/AUTH_CONTRACT.md:146-151` reserves native token delivery for future work. Phase 3 must introduce a dedicated native customer session realm plus server-side contract/tests before enabling login. The app never asks for SMS read permission, keeps access tokens in memory, stores only Keystore-encrypted refresh material, disables cleartext in release, and excludes credentials from backups/logs/analytics/crash reports. Customer sessions never receive staff permissions.

## Design system

Persian-first RTL, Vazirmatn variable font with its OFL license (`apps/web/public/fonts/Vazirmatn[wght].woff2`, `OFL.txt`), operator-supplied brand mark/wordmark (`assets/brand/manifest.json`, `assets/brand/README.md` — proprietary, no OSS license stated). Material 3 tokens are defined in `core:designsystem`; all user-facing text in `values/strings.xml` (Persian), numbers via `fa-IR` helpers, money as integer IRR with display-only toman conversion. Adaptive icon, splash, edge-to-edge, predictive back and adaptive layouts are app-level concerns.

## Verification

- `./gradlew --no-daemon test lint assembleDebug` from `apps/mobile`.
- API schema drift: check `apps/api/openapi.json` against `pnpm --filter @iranyaragh/api test` before changing any DTO.
- Android SDK present at `/home/solo/Android/Sdk` (API 36/37 platforms, build-tools 36/37); emulator image `android-37.1/google_apis_playstore_ps16k` available; no device attached at audit time.
- compileSdk 37.2 (required by pinned Compose/Hilt/Coil artifacts), targetSdk 36 (Play requirement since 2026-08-31), minSdk 26; targetSdk 36 avoids API 37 SMS-OTP withholding and mandatory large-screen resizability behavior changes while the app is built out.
- AGP 9 built-in Kotlin is used; the `org.jetbrains.kotlin.android` plugin is intentionally absent. Gradle wiring uses `project(":module")` rather than type-safe project accessors.

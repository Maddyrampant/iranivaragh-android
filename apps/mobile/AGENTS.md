# Mobile agent rules (scoped)

These extend, never replace, the repository root `AGENTS.md`.

- Keep native Android work inside `apps/mobile` plus `docs/mobile/**` and a scoped CI workflow. Any `apps/api`, `packages/contracts` or shared-doc change must be a separate, focused change with backend regression tests and an OpenAPI artifact update.
- Use the verified base SHA and `origin/main` recorded in `docs/mobile/EXECUTION.md`. Fetch before integrating; never force-push, reset other work, merge or deploy.
- Treat `apps/api/openapi.json`, `packages/contracts/src/**` and `docs/AUTH_CONTRACT.md` as authoritative. Do not invent endpoints, DTO fields, product IDs, prices, stock or successful payments.
- Never put credentials, OTPs, tokens, customer data or signing keys in source, logs, analytics, tests or git. No SMS read permission; no cleartext in release; no TLS bypass.
- All financial values are integer IRR in `Long`/`BigInteger` or decimal strings. Toman conversion is presentation-only. Never calculate prices client-side or replay ambiguous orders/payments with a new idempotency key.
- Customer sessions must never gain staff permissions. Native auth stays disabled until a dedicated customer native realm and refresh contract exist server-side.
- Do not disable tests or weaken security checks to make builds pass. Record real commands and results in `docs/mobile/EXECUTION.md`.
- After every code change run `./gradlew --no-daemon test lint assembleDebug` from `apps/mobile` (add `connectedAndroidTest` when a device/emulator is available).

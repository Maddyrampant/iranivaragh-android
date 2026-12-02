# احراز هویت Native

## وضعیت فعلی این مخزن

ورود در این نمونه **واقعی نیست**:

- `AppViewModel` با `UserProfile(isLoggedIn = true, ...)` و نام/شماره/کد اقتصادی ساختگی شروع می‌شود.
- `AuthScreen` شمارهٔ موبایل را فقط از نظر شکل `09xxxxxxxxx` بررسی می‌کند.
- کد تأیید ثابت `12345` است و در UI نمایش داده می‌شود.
- هیچ درخواستی به `/auth/**` ارسال نمی‌شود.
- هیچ access token، refresh token، Keystore، کوکی یا CSRF وجود ندارد.
- logout، لیست نشست‌ها و «نشست منقضی» همگی محلی هستند.

این رفتار فقط برای دموی UI قابل قبول است و باید قبل از production حذف شود.

## قرارداد هدف

قرارداد معتبر Native در worktree جداگانهٔ پروژهٔ اصلی قرار دارد:

```text
/home/solo/development/app irani yaragh/Iraniyaragh-auth-contract
docs/AUTH_CONTRACT.md
apps/api/openapi.json
```

مسیرهای مستقر در OpenAPI این worktree شامل موارد زیر است:

```text
POST /auth/customer/otp/request
POST /auth/customer/otp/verify
POST /auth/native/refresh
POST /auth/native/logout
GET  /auth/me
GET  /auth/sessions
DELETE /auth/sessions/{sessionId}
POST /auth/logout-all
```

برخی بخش‌های سند قرارداد مسیرها را به‌صورت route-relative (`/customer/otp/verify`, `/native/refresh`) نوشته‌اند؛ مسیر کامل زیر `/api/v1/auth` همان چیزی است که در OpenAPI آمده و کلاینت باید از آن استفاده کند.

## اصول قرارداد

- کلاینت: `client: "CUSTOMER_NATIVE_ANDROID"`.
- این کلاینت فقط customer است و permissionهای staff را نمی‌گیرد.
- access token از نوع Bearer با عمر ۶۰۰ ثانیه است.
- refresh token opaque با ۳۲ بایت تصادفی و کدگذاری base64url است.
- عمر مطلق نشست مشتری ۳۰ روز است.
- refresh و logout فقط از body استفاده می‌کنند؛ **بدون کوکی، بدون CSRF، بدون Origin**.
- هیچ refresh cookie مرورگر نباید داخل پاسخ Native بسته‌بندی شود.
- `instanceId` اجباری است: کدگذاری canonical base64url از ۳۲ بایت CSPRNG، دقیقاً ۴۳ کاراکتر، مطابق `^[A-Za-z0-9_-]{43}$`.
- `instanceId` در چالش OTP ذخیره/هش می‌شود و verify، refresh و logout باید همان مقدار را بفرستند.
- `instanceId` اتصال به app-instance است، نه احراز هویت دستگاه؛ نباید به‌عنوان عامل امنیتی قوی تبلیغ شود.
- refresh یک‌بارمصرف است و در یک تراکنش سریالی می‌چرخد. استفادهٔ مجدد = `AUTH_SESSION_REPLAYED` و revoke کل family.
- برای Native، پروتکل recovery پانزده‌ثانیه‌ای مرورگر وجود ندارد؛ اگر پاسخ refresh گم شد، کلاینت باید دوباره احراز هویت کند، نه اینکه توکن قبلی را دوباره بفرستد.
- logout idempotent است؛ توکن ناشناخته/منقضی/با instance متفاوت هم `200 {data:{}}` می‌دهد.
- refresh محدود به ۳۰ تلاش در دقیقه بر اساس hash IP امن است و `429 RATE_LIMITED` با `Retry-After` می‌دهد.

## درخواست OTP

مسیر: `POST /api/v1/auth/customer/otp/request`

```json
{
  "mobile": "+989000000000",
  "client": "CUSTOMER_NATIVE_ANDROID",
  "instanceId": "opaque-32-byte-base64url-instance-id"
}
```

پاسخ `202` شامل `challengeId`, `expiresInSeconds` (در قرارداد ۳۰۰), `resendAfterSeconds` (۶۰), `deliveryStatus` است. `deliveryStatus` ممکن است `accepted` یا `unknown_result` باشد؛ در حالت دوم UI باید عدم قطعیت را توضیح دهد و cooldown را نگه دارد.

نکته: کد OTP در قرارداد **شش رقم ASCII** است. mock فعلی پنج رقم است و باید اصلاح شود.

## تأیید OTP

مسیر: `POST /api/v1/auth/customer/otp/verify`

```json
{
  "challengeId": "opaque-id",
  "code": "123456",
  "deviceName": "Android",
  "client": "CUSTOMER_NATIVE_ANDROID",
  "instanceId": "same-canonical-32-byte-base64url-instance-id"
}
```

`deviceName` اختیاری، untrusted، trimmed، بدون control character و حداکثر ۱۵۰ کاراکتر است. چالش یک‌بارمصرف است و حداکثر پنج تلاش دارد. پاسخ موفق، بدنهٔ نشست Native است و هیچ کوکی تنظیم نمی‌کند.

## پاسخ نشست Native

```json
{
  "data": {
    "accessToken": "signed-jwt",
    "tokenType": "Bearer",
    "expiresInSeconds": 600,
    "refreshToken": "opaque-32-byte-base64url-value",
    "refreshExpiresAt": "2026-12-29T12:00:00.000Z",
    "principal": {
      "userId": "opaque-user-id",
      "sessionId": "opaque-session-id",
      "authenticationLevel": "CUSTOMER_OTP",
      "permissions": [],
      "authenticatedAt": "2026-11-29T12:00:00.000Z",
      "accessExpiresAt": "2026-11-29T12:10:00.000Z"
    }
  }
}
```

## Refresh و Logout

مسیر refresh: `POST /api/v1/auth/native/refresh`

```json
{
  "refreshToken": "opaque-32-byte-base64url-value",
  "instanceId": "same-canonical-32-byte-base64url-instance-id"
}
```

پاسخ، نشست چرخیده‌شده با access و refresh جدید است. مسیر logout: `POST /api/v1/auth/native/logout` با همان body؛ پاسخ `200 {data:{}}`.

قواعد کلاینت:

- فقط یک refresh هم‌زمان در پرواز باشد (single-flight).
- access token فقط در حافظه نگه داشته شود.
- refresh token فقط در حافظه و storage محافظت‌شده با Keystore نگه داشته شود.
- توکن‌ها در log، analytics، crash report، backup، URL یا query قرار نگیرند.
- روی `401` یک‌بار refresh و retry امن انجام شود؛ برای commandهای تجاری، retry با idempotency key و بدون تکرار کورکورانه.
- روی `AUTH_SESSION_REPLAYED` یا شکست refresh، نشست پاک و کاربر به ورود هدایت شود.
- `logout` باید حتی در خطای شبکه به‌صورت local best-effort نشست را پاک کند و در فرصت بعدی server revoke شود.

## شکاف استقرار

وضعیت واقعی بر اساس شواهد پروژهٔ اصلی:

- `/auth/native/refresh` و `/auth/native/logout` در `Iraniyaragh-auth-contract/apps/api/openapi.json` وجود دارند.
- `apps/api/openapi.json` در `Iraniyaragh-native-latest` این مسیرها را ندارد.
- `docs/mobile/EXECUTION.md` صریحاً می‌گوید native auth روی `origin/main` مستقر نیست و تست drift، «native auth remains disabled in deployed contract» را assert می‌کند.
- کلاینت اصلی در فاز ۳ فقط در برابر قرارداد پیاده‌سازی شده و production login تا deploy بک‌اند مسدود است.

بنابراین:

1. این نمونه نباید mock را با «ورود واقعی» جایگزین کند مگر backend قرارداد را merge و deploy کند.
2. قبل از فعال‌سازی، OpenAPI مستقر باید مسیرهای native را داشته باشد و تست contract/drift کلاینت اصلی پاس شود.
3. دکمهٔ ورود می‌تواند تا آن زمان غیرفعال یا با پیام «به‌زودی» باشد؛ نمایش کد `12345` در production ممنوع است.

## چک‌لیست پیاده‌سازی

- [ ] تولید `instanceId` با ۳۲ بایت CSPRNG و base64url بدون padding؛ ذخیرهٔ پایدار.
- [ ] نرمال‌سازی شماره به `+98...` و اعتبارسنجی canonical.
- [ ] پیاده‌سازی request/verify با `challengeId` و کد شش‌رقمی.
- [ ] ذخیرهٔ access در حافظه و refresh در Keystore-encrypted storage.
- [ ] پیاده‌سازی single-flight refresh و صف درخواست‌های 401.
- [ ] پیاده‌سازی logout و logout-all با پاک‌سازی کامل محلی.
- [ ] مدیریت `AUTH_CHALLENGE_INVALID`, `AUTH_CHALLENGE_EXPIRED`, `AUTH_SESSION_INVALID`, `AUTH_SESSION_REPLAYED`, `RATE_LIMITED`.
- [ ] حذف پروفایل پیش‌فرض و کد آزمایشی.
- [ ] `allowBackup=false` یا exclude کردن token storage.
- [ ] تست‌های unit برای instance، token store، refresh concurrency و 401.
- [ ] تست contract در برابر OpenAPI مستقر.

## معیار پذیرش

- هیچ token یا کد OTP در log/backup/UI debug دیده نشود.
- دو refresh هم‌زمان فقط یکی موفق شود و family revoke درست مدیریت شود.
- instance mismatch پذیرفته نشود.
- logout idempotent باشد.
- بعد از process death، نشست امن بازیابی یا کاربر مجدداً وارد شود.
- ورود واقعی تا deploy بک‌اند خاموش بماند.

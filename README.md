# ایرانی یراق — اپ اندروید

اپ مشتری ایرانی یراق با Kotlin و Jetpack Compose.

- مخزن: `https://github.com/Maddyrampant/iranivaragh-android`
- شاخهٔ اصلی: `main`
- اپ canonical: [`apps/mobile`](apps/mobile)
- نمونهٔ اولیهٔ تاریخی: [`app`](app) — فقط برای مرجع؛ مبنای توسعهٔ جدید نیست.

## وضعیت

اپ canonical یک پروژهٔ Android چندماژوله است و کاتالوگ، جستجو، جزئیات محصول، سبد، سفارش، حساب کاربری و سرویس‌های محتوا را پوشش می‌دهد. قرارداد API مرجع `https://iraniyaragh.com/api/v1/` است.

محدودیت‌های مهم:

- احراز هویت Native تا deploy شدن قرارداد `/auth/native/*` روی backend فعال نیست.
- پرداخت زنده، FCM، بارگذاری فایل درب سفارشی و ثبت مرجوعی مشتری همچنان به قرارداد backend وابسته‌اند.
- App Links تا انتشار `assetlinks.json` قابل اتکا نیستند.

وضعیت دقیق در [`docs/mobile/EXECUTION.md`](docs/mobile/EXECUTION.md) و [`docs/mobile/API_PARITY.md`](docs/mobile/API_PARITY.md) ثبت شده است.

## شروع سریع

پیش‌نیازها: JDK 17 و Android SDK.

```properties
# apps/mobile/local.properties
sdk.dir=/home/solo/Android/Sdk
```

ساخت و تست:

```bash
cd apps/mobile
GRADLE_USER_HOME=/tmp/opencode/gradle-home ./gradlew --no-daemon test lint assembleDebug
```

خروجی APK:

```text
apps/mobile/app/build/outputs/apk/debug/app-debug.apk
```

`local.properties`، خروجی‌های build و فایل‌های محلی Gradle/IDE نباید کامیت شوند.

## ساختار

```text
.
├── apps/mobile/          # اپ canonical چندماژوله
│   ├── app/
│   ├── core/
│   ├── feature/
│   └── benchmark/
├── apps/api/openapi.json # قرارداد authoritative برای تست drift
├── docs/mobile/          # معماری، parity، اجرا و چک‌لیست انتشار
├── app/                  # نمونهٔ اولیهٔ legacy
├── docs/                 # مستندات نمونهٔ اولیه
└── SERVER_REQUIREMENTS.md
```

## مستندات اپ canonical

- [معماری](docs/mobile/ARCHITECTURE.md)
- [API parity](docs/mobile/API_PARITY.md)
- [اجرا و نتایج verify](docs/mobile/EXECUTION.md)
- [چک‌لیست انتشار](docs/mobile/RELEASE_CHECKLIST.md)

## امنیت

- هیچ credential، OTP، token، دادهٔ مشتری یا کلید امضا نباید در source یا git قرار بگیرد.
- کلید release باید خارج از مخزن نگه داشته شود.
- `debug.keystore` موجود در ریشه فقط برای build نوع debug است.

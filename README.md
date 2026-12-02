# ایرانی یراق — نمونهٔ اندروید

اپ اندروید بومی (Kotlin + Jetpack Compose) برای فروشگاه ایرانی یراق. این مخزن یک **نمونهٔ UI و یکپارچه‌سازی زندهٔ کاتالوگ** است، نه نسخهٔ نهایی فروشگاه. سورس کامل اپ در همین مخزن قرار دارد و فقط خروجی‌های build، فایل‌های محلی Gradle/IDE و `local.properties` طبق `.gitignore` خارج از مخزن نگه داشته می‌شوند.

> مخزن خصوصی است: `https://github.com/Maddyrampant/iranivaragh-android`
>
> شاخهٔ اصلی: `main` — کامیت پایه: `3ed95dc Initial Android app with live catalog and search`

## وضعیت واقعی در یک نگاه

| حوزه | وضعیت | منبع داده |
|---|---|---|
| خانه | زنده + بخش‌های محلی | دسته‌ها، برندها و محصولات از API؛ بنرها، مقالات و پیشنهادها محلی |
| فروشگاه | زنده + فیلتر محلی | محصولات از API؛ فیلتر، مرتب‌سازی و صفحه‌بندی سمت کلاینت |
| جستجو | زنده، فقط صفحهٔ اول | `GET /search/products` با `perPage=24` |
| جزئیات محصول | زنده | جزئیات، موجودی variantها و محصولات مرتبط از API |
| سبد خرید | محلی / mock | بدون API، بدون ماندگاری |
| تسویه و پرداخت | محلی / mock | بدون درگاه واقعی |
| سفارش‌ها | محلی / mock | بدون API |
| ورود و پروفایل | mock | کد آزمایشی `12345`، بدون توکن واقعی |
| علاقه‌مندی‌ها | محلی | فقط در حافظه |
| درب سفارشی | محلی / mock | برآورد و گردش سفارش ساختگی |
| اعتبار، فاکتور، اعلان، دیدگاه، مرجوعی، مقاله | محلی / mock | داده‌های نمونهٔ داخل اپ |
| پشتیبانی و تنظیمات | محلی | تم و ترجیحات ذخیره نمی‌شوند |

جزئیات کامل در [ماتریس وضعیت امکانات](docs/03_FEATURE_STATUS.md) و [ماتریس اتصال به بک‌اند](docs/05_BACKEND_WIRING.md) آمده است.

## زنجیرهٔ فنی

- Kotlin `2.2.21`
- Jetpack Compose با BOM `2026.01.01` و Material 3
- Navigation Compose `2.9.7`
- Retrofit `3.0.0` + kotlinx.serialization `1.9.0`
- OkHttp `4.12.0`
- Coil `3.3.0`
- AGP `8.10.1` / Gradle `8.11.1` / Java 17
- `minSdk=24`, `targetSdk=36`, `compileSdk=36`
- دامنهٔ API: `https://iraniyaragh.com/api/v1/`

## شروع سریع

پیش‌نیاز: Android SDK در `/home/solo/Android/Sdk` و فایل `local.properties` شامل:

```properties
sdk.dir=/home/solo/Android/Sdk
```

در این محیط، اسکریپت init سراسری Gradle با تنظیم repositories تداخل دارد. برای بیلد، آن را موقتاً کنار بگذارید و بعد برگردانید:

```bash
mv /home/solo/.gradle/init.d/agon-mirror.gradle /tmp/opencode/agon-mirror.gradle.bak
./gradlew :app:assembleDebug --console=plain
mv /tmp/opencode/agon-mirror.gradle.bak /home/solo/.gradle/init.d/agon-mirror.gradle
```

خروجی: `app/build/outputs/apk/debug/app-debug.apk`

اجرای امولاتور و نصب:

```bash
/home/solo/Android/Sdk/emulator/emulator -avd Medium_Phone \
  -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect \
  -no-snapshot-load -no-snapshot-save -memory 2048 -cores 2 -skip-adb-auth

adb wait-for-device
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.agon.app/.MainActivity
```

راهنمای کامل build، امولاتور، حافظه و عیب‌یابی: [docs/08_BUILD_AND_ENVIRONMENT.md](docs/08_BUILD_AND_ENVIRONMENT.md)

## ساختار مخزن

```text
.
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/agon/app/
│       │   ├── MainActivity.kt              # NavHost و اسکلت اپ
│       │   ├── data/
│       │   │   ├── Models.kt                # مدل‌های دامنه
│       │   │   ├── CatalogRepository.kt     # داده‌های نمونهٔ محلی
│       │   │   ├── PersianFormatters.kt     # اعداد و پول فارسی
│       │   │   └── remote/                  # Retrofit، DTO، mapper، repository زنده
│       │   ├── ui/
│       │   │   ├── components/             # کارت محصول، تصویر، بنر برند
│       │   │   ├── screens/                 # صفحات Compose
│       │   │   └── theme/                   # تم، رنگ، فونت، فاصله‌ها
│       │   └── viewmodel/AppViewModel.kt    # state مرکزی و منطق UI
│       └── res/                             # فونت وزیرمتن، تصاویر، رشته‌ها
├── docs/                                    # مستندات مهندسی
├── SERVER_REQUIREMENTS.md                   # شکاف‌ها و الزامات API
├── debug.keystore                           # فقط برای بیلد debug
├── gradle/ , gradlew , gradlew.bat
└── settings.gradle.kts , build.gradle.kts
```

## مستندات

- [فهرست مستندات](docs/README.md)
- [دامنه و محدودهٔ محصول](docs/01_PRODUCT_AND_SCOPE.md)
- [معماری کلاینت](docs/02_ARCHITECTURE.md)
- [وضعیت امکانات](docs/03_FEATURE_STATUS.md)
- [یکپارچه‌سازی API](docs/04_API_INTEGRATION.md)
- [نقشهٔ اتصال به پروژهٔ اصلی](docs/05_BACKEND_WIRING.md)
- [احراز هویت Native](docs/06_NATIVE_AUTH.md)
- [مدل داده و پول](docs/07_DATA_AND_MONEY.md)
- [بیلد و محیط](docs/08_BUILD_AND_ENVIRONMENT.md)
- [تست و تضمین کیفیت](docs/09_TESTING_AND_QA.md)
- [امنیت](docs/10_SECURITY.md)
- [آمادگی انتشار](docs/11_RELEASE_READINESS.md)
- [عملیات و عیب‌یابی](docs/12_OPERATIONS_AND_TROUBLESHOOTING.md)
- [نقشهٔ راه](docs/13_ROADMAP.md)
- [تغییرات](docs/14_CHANGELOG.md)
- [تصمیم‌های معماری](docs/15_DECISIONS.md)
- [الزامات سمت سرور](SERVER_REQUIREMENTS.md)

## هشدارهای مهم

- این اپ **آمادهٔ فروش واقعی نیست**. ورود، سبد، پرداخت و سفارش‌ها واقعی نیستند.
- پروفایل کاربر به‌صورت پیش‌فرض «واردشده» با دادهٔ ساختگی مقداردهی شده است؛ این رفتار فقط برای نمایش UI است.
- refresh token، ذخیره‌سازی امن، همگام‌سازی سبد و idempotency در این مخزن وجود ندارد.
- قرارداد احراز هویت Native در worktree جداگانهٔ پروژهٔ اصلی وجود دارد، اما روی `origin/main` مستقر نشده است؛ تا زمان deploy نباید ورود واقعی فعال شود.
- پرداخت زنده، بارگذاری فایل درب سفارشی، FCM و ثبت مرجوعی مشتری در قرارداد مستقر هنوز شکاف دارند.

## مرجع پروژهٔ اصلی

پروژهٔ اصلی در محیط توسعهٔ محلی:

```text
/home/solo/development/app irani yaragh/Iraniyaragh-native-latest
```

کلاینت بومی کامل و ماژولار پروژهٔ اصلی در `apps/mobile` قرار دارد و قرارداد API در `apps/api/openapi.json` است. توصیهٔ مهندسی این است که طراحی این مخزن به `apps/mobile` منتقل شود و لایهٔ network/auth/cart/checkout موجود پروژهٔ اصلی دوباره‌سازی نشود. جزئیات در [نقشهٔ اتصال](docs/05_BACKEND_WIRING.md) آمده است.

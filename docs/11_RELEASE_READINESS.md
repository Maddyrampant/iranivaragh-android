# آمادگی انتشار

## وضعیت

این مخزن **قابل انتشار در فروشگاه نیست**. یک نمونهٔ UI با کاتالوگ زنده و تجارت mock است. هر انتشار عمومی قبل از رفع مسدودکننده‌های زیر ممنوع است.

## مسدودکننده‌ها

### محصول و تجارت

- [ ] سبد، checkout، پرداخت و سفارش واقعی نیستند.
- [ ] پرداخت زنده و callback تأیید نشده است.
- [ ] مرجوعی مشتری endpoint مستقر ندارد.
- [ ] درب سفارشی تعرفه/مدل production و بارگذاری فایل کامل ندارد.
- [ ] FCM/device token وجود ندارد.
- [ ] دیدگاه واقعی و moderation وصل نشده است.

### امنیت

- [ ] پروفایل پیش‌فرض واردشده و OTP آزمایشی حذف نشده‌اند.
- [ ] auth native روی backend مستقر نشده است.
- [ ] token storage امن وجود ندارد.
- [ ] release signing و R8 تنظیم نشده‌اند.
- [ ] `allowBackup` و network security config مرور نشده‌اند.

### کیفیت

- [ ] هیچ تست خودکاری وجود ندارد.
- [ ] CI وجود ندارد.
- [ ] lint/typecheck gate وجود ندارد.
- [ ] process death، rotation و tablet تست نشده‌اند.
- [ ] خطای TLS/timeout سرور به‌صورت پایدار مدیریت نشده است.

### انتشار و عملیات

- [ ] App Links و `assetlinks.json` (در بررسی ۴۰۴ بود).
- [ ] سیاست حریم خصوصی و شرایط استفاده نهایی.
- [ ] آیکون/اسپلش/برندینگ دارای مجوز.
- [ ] نسخه‌بندی و changelog انتشار.
- [ ] مانیتورینگ crash/ANR و تحلیل.
- [ ] برنامهٔ rollback و پشتیبانی.

## چک‌لیست انتشار

### 1. قرارداد و backend

- [ ] OpenAPI مستقر با کلاینت هم‌راستا و تست drift.
- [ ] native auth merge/deploy و تست پذیرش.
- [ ] پرداخت و بازگشت درگاه با host allowlist.
- [ ] تعرفه و مدل درب سفارشی seed شده.
- [ ] FCM contract یا حذف ادعای push.
- [ ] returns config و مسیر ثبت/پیگیری روشن.

### 2. کلاینت

- [ ] حذف تمام fixtureها و دادهٔ ساختگی.
- [ ] state پایدار و offline-safe برای کاتالوگ.
- [ ] session امن و refresh single-flight.
- [ ] idempotency و server-verified totals.
- [ ] HTML/URL sanitize.
- [ ] حذف debug logging و mock profile.
- [ ] accessibility، RTL، dark theme و large screen.

### 3. کیفیت

- [ ] unit، contract و instrumentation سبز.
- [ ] lint بدون خطای جدید.
- [ ] تست دستی روی دستگاه واقعی.
- [ ] تست پرداخت در محیط staging.
- [ ] تست خطا/قطع شبکه/process death.
- [ ] بررسی مصرف حافظه و startup.

### 4. انتشار

- [ ] کلید release در secret manager.
- [ ] AAB امضاشده و نسخه‌بندی‌شده.
- [ ] Data safety و privacy policy در Play.
- [ ] تصاویر و متن فروشگاه.
- [ ] staged rollout و برنامهٔ پایش.
- [ ] rollback/disable payment در صورت خطا.

## نسخه‌بندی

- `versionCode` و `versionName` باید در CI یا release script افزایش یابند.
- نسخهٔ قرارداد API و نسخهٔ اپ باید در release note ثبت شود.
- تغییر شکستن‌پذیر قرارداد نیازمند feature flag یا نسخهٔ جدید است.

## استراتژی امضا

- debug keystore موجود فقط debug است.
- release keystore باید خارج از مخزن و در CI secret باشد.
- از Play App Signing استفاده شود.
- checksum artifact در release record ثبت شود.

## معیار Go/No-Go

انتشار فقط وقتی «Go» است که:

1. هیچ مسدودکنندهٔ تجارت/امنیت باز نباشد.
2. پرداخت و auth در staging با شواهد پاس شده باشند.
3. تست‌های حیاتی در CI سبز باشند.
4. مانیتورینگ و rollback آماده باشد.
5. تیم پشتیبانی و مالک محصول تأیید نهایی داده باشند.

موفقیت build یا نصب APK به‌تنهایی معیار پذیرش نیست.

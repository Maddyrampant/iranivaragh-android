# نقشهٔ راه

هدف نهایی: تبدیل این نمونهٔ UI به تجربهٔ production داخل کلاینت بومی پروژهٔ اصلی، با استفاده از قرارداد و زیرساخت موجود.

## فازها

### فاز 0 — تثبیت نمونه (انجام‌شده)

- کاتالوگ، جستجو و جزئیات زنده.
- رفع DTO، partial failure، سقف `perPage` و باگ گالری.
- تست دستی روی امولاتور.
- مستندسازی و مخزن خصوصی.

خروج: نمونهٔ قابل اجرا و مستند، با تفکیک صریح live/mock.

### فاز 1 — پورت طراحی و کاتالوگ (اولویت بالا)

- انتقال design tokens و کامپوننت‌ها به `core:designsystem`.
- جایگزینی Home/Shop/Search/Product در `apps/mobile` با طراحی این مخزن.
- استفاده از `core:network` و repositoryهای اصلی؛ حذف fixture کاتالوگ.
- وصل‌کردن homepage hero/banners/collections/shop، فیلترها، suggest/popular/click و reviews summaries.
- ETag/304، URL normalization، partial success و retry.

خروج: کاتالوگ کامل server-driven، بدون preload کل کاتالوگ، با تست contract/UI.

### فاز 2 — حساب و نشست

- فعال‌سازی auth native بعد از deploy بک‌اند.
- OTP شش‌رقمی، instanceId، Keystore، refresh single-flight و logout.
- پروفایل/آدرس از `/customers/me`.
- wishlist و merge.

خروج: ورود واقعی و امن، بدون token leakage، با تست replay/process death.

### فاز 3 — سبد، تسویه و سفارش

- سبد سرورمحور و merge مهمان.
- coupon server-side و quote/version.
- checkout preview و ساخت سفارش idempotent.
- payment handoff و server-verified result.
- سفارش، لغو و فاکتور.

خروج: خرید end-to-end در staging، بدون پرداخت تکراری یا مبلغ کلاینتی.

### فاز 4 — خدمات حساب

- اعتبار و ledger.
- فاکتور و PDF.
- اعلان in-app و unread.
- دیدگاه با moderation.
- مرجوعی gated by config.
- بلاگ و پشتیبانی.

خروج: تمام صفحات حساب از API واقعی، بدون دادهٔ ساختگی.

### فاز 5 — درب سفارشی

- مدل/متریال production و visibility.
- quote-preview و سفارش.
- draft/submit/accept/cancel/messages/files/payment.
- وضعیت تولید و پیام‌ها.

خروج: quote سرور مبنای پرداخت، فایل/پیام قابل ردیابی، fail-closed.

### فاز 6 — سخت‌سازی و انتشار

- تست unit/contract/instrumentation و CI.
- R8، signing، network security config.
- حذف mock/debug logging.
- App Links، privacy، store assets.
- مانیتورینگ و rollback.

خروج: Go/No-Go طبق [11_RELEASE_READINESS.md](11_RELEASE_READINESS.md).

## وابستگی‌ها

| فاز | وابسته به |
|---|---|
| 1 | تصمیم تیم روی پورت به `apps/mobile` |
| 2 | merge/deploy قرارداد native auth |
| 3 | پذیرش پرداخت و idempotency backend |
| 4 | قرارداد PDF/اعلان/مرجوعی |
| 5 | seed تعرفه و قرارداد فایل/پیام |
| 6 | همهٔ فازهای قبل |

## ریسک‌ها

- واگرایی دو کلاینت در صورت نگه‌داشتن اپ مستقل.
- ناپایداری/TLS سرور production.
- قرارداد ناقص OpenAPI برای homepage/search/filters.
- پرداخت و auth وابسته به deploy backend.
- محدودیت حافظهٔ محیط توسعه.
- نبود تست خودکار و ریسک regression در پورت UI.

## اولویت فوری

1. تصمیم رسمی: پورت به کلاینت اصلی یا ادامهٔ اپ مستقل.
2. شروع فاز 1 با Home/Shop/Search/Product.
3. هم‌زمان پیگیری deploy native auth و تکمیل OpenAPI.
4. افزودن CI و تست contract قبل از هر تغییر تجاری.

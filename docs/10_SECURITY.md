# امنیت

## دامنه و مدل تهدید

این نمونه در وضعیت فعلی فقط کاتالوگ عمومی را واقعی مصرف می‌کند؛ ریسک اصلی، **انتقال نادرست همین کد به production** و فعال‌کردن mock به‌عنوان قابلیت واقعی است.

تهدیدهای مهم برای نسخهٔ production:

- سرقت یا replay refresh token.
- نشت access/refresh token از log، backup، crash report یا URL.
- جعل پرداخت/سفارش با تکیه بر state کلاینت.
- دستکاری قیمت، تعداد یا اعتبار در کلاینت.
- CSRF/cookie در سبد مهمان مرورگری.
- بازکردن HTML/URL مخرب از سرور.
- نشت دادهٔ مشتری از backup یا فایل محلی.
- ارسال مکرر command بدون idempotency و ایجاد سفارش/پرداخت تکراری.
- redirect به درگاه جعلی یا host خارج از allowlist.

## وضعیت امنیتی فعلی

### نقاط قوت

- فقط مجوز `INTERNET` در manifest وجود دارد.
- هیچ WebView یا اجرای HTML/JS دلخواه وجود ندارد.
- base URL روی HTTPS است.
- `targetSdk=36` است و cleartext به‌صورت پیش‌فرض محدود می‌شود.
- endpointهای عمومی بدون توکن مصرف می‌شوند.
- دادهٔ حساس واقعی در مخزن نیست.

### ریسک‌ها و شکاف‌ها

1. **پروفایل پیش‌فرض واردشده**: `AppViewModel` با کاربر ساختگی logged-in شروع می‌شود. این رفتار در production خطرناک و گمراه‌کننده است.
2. **OTP آزمایشی**: کد `12345` در UI نمایش داده می‌شود و هیچ تماس شبکه‌ای ندارد.
3. **بدون token storage**: هیچ Keystore، refresh rotation یا session management وجود ندارد.
4. **`android:allowBackup="true"`**: در صورت افزودن دادهٔ حساس، backup می‌تواند آن را خارج کند.
5. **بدون network security config**: pinning، cleartext policy صریح و trust anchor سفارشی وجود ندارد.
6. **debug keystore در مخزن**: فقط debug است، اما نباید با release اشتباه شود.
7. **release بدون minify**: `isMinifyEnabled=false` و ProGuard/R8 برای release تنظیم نشده است.
8. **HTTP logging**: در debug سطح `BASIC` فعال است. با افزودن auth، URLها/هدرها می‌توانند حساس شوند؛ باید redact شود.
9. **بدون idempotency**: commandهای تجاری در نمونه وجود ندارند، اما در اتصال باید اجباری شوند.
10. **بدون sanitize مرکزی HTML**: `Html.fromHtml` امن‌تر از WebView است، اما ساختار و لینک‌ها مدیریت نشده‌اند.
11. **دادهٔ ساختگی PII**: نام/شماره/آدرس/کد اقتصادی نمونه باید حذف شود.

## الزامات production

### نشست و توکن

- access token فقط در حافظه.
- refresh token فقط در storage محافظت‌شده با Android Keystore (مثلاً Security Crypto) و نه در SharedPreferences ساده.
- `allowBackup=false` یا exclude کردن فایل token.
- حذف token از log، analytics، crash report، screenshot و URL.
- single-flight refresh و پاک‌سازی نشست روی replay.
- logout محلی حتی در خطای شبکه.

### شبکه

- HTTPS اجباری و network security config صریح.
- در صورت نیاز، certificate pinning با برنامهٔ rotation.
- host allowlist برای پرداخت/بازگشت از درگاه.
- عدم ارسال token در query.
- timeout و retry فقط برای idempotentها؛ commandها با idempotency key.
- استفاده از `Idempotency-Key` پایدار برای checkout/cart/order/payment.

### تجارت

- هیچ مبلغ، تخفیف، مالیات، اعتبار یا موجودی نهایی در کلاینت محاسبه نشود.
- quote/version/revision سرور حفظ و تغییرات قیمت به کاربر نشان داده شود.
- پرداخت فقط با نتیجهٔ server-verified نهایی شود؛ callback جعلی رد شود.
- سفارش و پرداخت با یک کلید idempotent، حتی در retry پس از قطع ارتباط.
- سبد مهمان مرورگری با CSRF/cookie proof؛ native از قرارداد خودش.

### محتوا

- HTML سرور با allowlist sanitize شود.
- `AnnotatedString.fromHtml` پس از حذف تگ‌های خطرناک و تصاویر ناخواسته.
- URLهای خارجی فقط با allowlist و بدون اجرای خودکار.
- content description و لینک‌های امن.

### انتشار

- کلید release جدا، در Keystore/secret manager، خارج از مخزن.
- R8/minify و keep ruleهای تست‌شده.
- امضای AAB/APK و تأیید checksum.
- اسکن dependency و lint.
- حذف debug logging و mock data.
- سیاست privacy و شرایط استفاده.

## حریم خصوصی

- OTP و شمارهٔ موبایل دادهٔ حساس‌اند؛ در log و analytics نباید ثبت شوند.
- `deviceName` فقط نمایشی و untrusted است.
- دادهٔ آدرس/فاکتور/اعتبار فقط از API مجاز و با دسترسی مشتری.
- backup و export باید حداقل داده را منتقل کنند.
- برای analytics، شناسه‌های غیرقابل بازگشت و رضایت کاربر لازم است.

## چک‌لیست امنیتی قبل از انتشار

- [ ] حذف `UserProfile` پیش‌فرض و کد آزمایشی.
- [ ] پیاده‌سازی auth native طبق [06_NATIVE_AUTH.md](06_NATIVE_AUTH.md).
- [ ] `allowBackup=false` یا exclude storage حساس.
- [ ] network security config و HTTPS-only.
- [ ] R8 و release signing.
- [ ] حذف debug HTTP logging از release.
- [ ] idempotency و server-verified totals.
- [ ] sanitize HTML و URL.
- [ ] تست نشت token و backup.
- [ ] اسکن dependency و بررسی مجوزها.

# عملیات و عیب‌یابی

## سرور production

در بررسی‌ها، سرور گاهی ناپایدار بود:

- `catalog/shop` و `catalog/categories/tree` چند بار `TLS connect error: unexpected eof` یا timeout دادند و بعد ۲۰۰ شدند.
- categories/brands حدود ۳ تا ۵ ثانیه طول کشیدند.
- products در یک بررسی بیشتر از ۶۰ ثانیه timeout داد؛ بعداً با `perPage=48` در حدود ۱.۳ ثانیه پاسخ داد.
- search با `perPage>24` همیشه `400 INVALID_REQUEST` می‌دهد؛ این خطای سرور نیست، نقض قرارداد است.

بررسی سریع از host:

```bash
curl -4 -sS --max-time 20 -D - \
  'https://iraniyaragh.com/api/v1/catalog/categories' | head
```

```bash
curl -4 -sS --max-time 30 -D - \
  'https://iraniyaragh.com/api/v1/catalog/products?page=1&perPage=48' | head
```

```bash
curl -4 -sS --max-time 20 -D - \
  'https://iraniyaragh.com/api/v1/search/products?q=elka&page=1&perPage=24&sortBy=relevance' | head
```

`api.iraniyaragh.com` را استفاده نکنید؛ در بررسی timeout داد.

## رفتار کلاینت در خطا

- categories/brands: خطا باعث lookups خالی می‌شود؛ `lookupsLoaded=false` می‌ماند و بارگذاری بعدی دوباره تلاش می‌کند.
- products: خطای صفحهٔ اول باعث `productsFailed=true` و در صورت خالی بودن لیست، حالت `ERROR` می‌شود.
- خطای صفحات بعدی با `break` نادیده گرفته می‌شود.
- availability: خطا باعث می‌شود موجودی خالی بماند و جزئیات همچنان نمایش داده شود.
- related: خطا باعث لیست مرتبط خالی می‌شود.
- search/detail: خطا پیام فارسی و retry دارد.
- OkHttp فقط `retryOnConnectionFailure=true` دارد؛ retry idempotent سفارشی و backoff در این نمونه وجود ندارد.

## مشکلات رایج بیلد

### خطای repository از init script

نشانه:

```text
Build was configured to prefer settings repositories over project repositories
but repository 'maven' was added by initialization script
```

راه‌حل: `agon-mirror.gradle` را موقتاً کنار بگذارید و بعد برگردانید. جزئیات در [08_BUILD_AND_ENVIRONMENT.md](08_BUILD_AND_ENVIRONMENT.md).

### SDK پیدا نشد

- `local.properties` با `sdk.dir=/home/solo/Android/Sdk` بسازید.
- `ANDROID_HOME`/`ANDROID_SDK_ROOT` را در صورت نیاز export کنید.

### حافظه کم

- امولاتور را با PID ببندید: `adb emu kill`.
- `./gradlew --stop`
- `pkill -f '[G]radleDaemon'`
- `pkill -f '[K]otlinCompileDaemon'`
- `adb kill-server`
- از `pkill -f qemu-system` بدون bracket پرهیز کنید.

### بیلد کند

- اولین بیلد سرد است.
- `org.gradle.caching=true` و `parallel=true` فعال‌اند.
- اگر build از cache خراب استفاده می‌کند، `./gradlew clean` یا حذف `app/build` را بررسی کنید.

## مشکلات رایج امولاتور

- اگر دستگاه در `adb devices` نیست، `-skip-adb-auth` و `adb kill-server && adb start-server`.
- اگر صفحه سفید است، logcat را ببینید:

```bash
adb logcat -d | grep -iE 'com.agon|AndroidRuntime|FATAL'
```

- اگر UI dump خالی است، بعد از `adb shell input keyevent 82` یا unlock دوباره تلاش کنید.
- اگر مختصات کلیک اشتباه است، resolution یا dump تازه را بررسی کنید.

## مشکلات جستجو

- نتیجهٔ خالی با query یک‌حرفی طبیعی است؛ کلاینت حداقل ۲ کاراکتر می‌فرستد.
- اگر حرف اول گم می‌شود، احتمالاً focus/IME است؛ کاراکتربه‌کاراکتر تایپ کنید و لاگ درخواست را ببینید.
- خطای ۴۰۰ با `perPage>24` را با کاهش به ۲۴ رفع کنید.
- برای دیدن URL واقعی در debug، `HttpLoggingInterceptor` سطح BASIC را در logcat جستجو کنید.

## مشکلات تصویر

- URLهای root-relative (`/images/...`) در این نمونه normalize نمی‌شوند.
- اگر تصویر لود نمی‌شود، absolute بودن URL و HTTPS بودن آن را بررسی کنید.
- media ممکن است ویدیو باشد؛ mapper فعلی kind را فیلتر نمی‌کند.

## بررسی سریع سلامت اپ

```bash
adb shell dumpsys package com.agon.app | head -40
adb shell am force-stop com.agon.app
adb shell am start -n com.agon.app/.MainActivity
adb logcat -c
# چند تعامل انجام دهید
adb logcat -d | grep -iE 'com.agon|OkHttp|AndroidRuntime' | tail -100
```

## بازیابی محیط

```bash
adb shell pm clear com.agon.app
adb uninstall com.agon.app
adb emu kill
adb kill-server
./gradlew --stop
```

## چه چیزی را در گزارش باگ ثبت کنیم

- نسخهٔ commit و زمان.
- AVD/resolution و نسخهٔ Android.
- endpoint و پارامترهای درخواست (بدون token).
- کد HTTP و بدنهٔ خطا.
- logcat فیلترشده.
- screenshot/UI dump.
- آیا خطا قابل تکرار است و بعد از retry برطرف می‌شود.

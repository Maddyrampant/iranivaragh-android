# بیلد و محیط

## نسخه‌ها

| ابزار | نسخه |
|---|---|
| JDK | 17 |
| Gradle wrapper | 8.11.1 |
| AGP | 8.10.1 |
| Kotlin | 2.2.21 |
| Compose BOM | 2026.01.01 |
| Navigation Compose | 2.9.7 |
| Retrofit | 3.0.0 |
| OkHttp | 4.12.0 |
| kotlinx.serialization | 1.9.0 |
| Coil | 3.3.0 |
| compileSdk / targetSdk | 36 |
| minSdk | 24 |
| applicationId | `com.agon.app` |
| Android SDK | `/home/solo/Android/Sdk` |
| AVD تست‌شده | `Medium_Phone` |

## پیش‌نیازهای محلی

`local.properties` (در `.gitignore` است و باید محلی ساخته شود):

```properties
sdk.dir=/home/solo/Android/Sdk
```

`debug.keystore` در ریشهٔ مخزن عمداً commit شده تا بیلد debug در محیط‌های تازه کار کند:

- alias: `androiddebugkey`
- store/key password: `android`
- فقط برای debug؛ هرگز برای release استفاده نشود.

## مشکل init script سراسری Gradle

در این محیط فایل زیر باعث خطای repository resolution می‌شود:

```text
/home/solo/.gradle/init.d/agon-mirror.gradle
```

خطای مشاهده‌شده:

```text
Build was configured to prefer settings repositories over project repositories
but repository 'maven' was added by initialization script
```

راه‌حل تست‌شده: موقتاً کنار گذاشتن و بازگرداندن:

```bash
mv /home/solo/.gradle/init.d/agon-mirror.gradle /tmp/opencode/agon-mirror.gradle.bak
./gradlew :app:assembleDebug --console=plain
mv /tmp/opencode/agon-mirror.gradle.bak /home/solo/.gradle/init.d/agon-mirror.gradle
```

اگر shell قطع شد، بازگردانی را دستی انجام دهید. اسکریپت سراسری را حذف یا دائمی تغییر ندهید مگر با هماهنگی محیط.

گزینهٔ جایگزین که در پروژهٔ اصلی استفاده شده، `GRADLE_USER_HOME` جداگانه است:

```bash
GRADLE_USER_HOME=/tmp/opencode/gradle-home ./gradlew ...
```

## بیلد

```bash
./gradlew :app:assembleDebug --console=plain
```

خروجی:

```text
app/build/outputs/apk/debug/app-debug.apk
```

بیلد release در این مخزن تنظیم نشده است: `isMinifyEnabled=false`، signing release ندارد و artifact قابل انتشار تولید نمی‌کند.

## نصب و اجرا

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.agon.app/.MainActivity
```

پاک کردن دادهٔ اپ:

```bash
adb shell pm clear com.agon.app
```

## امولاتور

فقط AVD `Medium_Phone` در این محیط تست شده است:

```bash
/home/solo/Android/Sdk/emulator/emulator -avd Medium_Phone \
  -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect \
  -no-snapshot-load -no-snapshot-save -memory 2048 -cores 2 -skip-adb-auth
```

- بوت در بررسی حدود ۲۶ تا ۲۸ ثانیه بود.
- `-no-window` برای صرفه‌جویی منابع است.
- `-gpu swiftshader_indirect` برای محیط بدون GPU.
- `-no-snapshot-load/-save` برای جلوگیری از state خراب قبلی.
- اگر adb به دستگاه دیگری وصل است، از `-s emulator-5554` استفاده کنید.

بررسی UI بدون چشم:

```bash
adb shell uiautomator dump /sdcard/window.xml
adb pull /sdcard/window.xml /tmp/opencode/window.xml
```

برای کلیک متن‌محور، مختصات را از XML بگیرید یا از Page Source استفاده کنید. نمونهٔ تب‌های پایین در بررسی:

- جستجو: حدود `(539, 2275)`
- فروشگاه: حدود `(759, 2275)`

مختصات به resolution و AVD وابسته است؛ همیشه از dump تازه استفاده کنید.

## حافظه

محیط حافظه محدود است. پس از تست:

```bash
adb emu kill
adb kill-server
./gradlew --stop
pkill -f '[G]radleDaemon'
pkill -f '[K]otlinCompileDaemon'
```

- `pkill -f qemu-system` بدون bracket ممکن است پروسه‌های دیگر را هم بکشد؛ از PID یا الگوی bracket استفاده کنید.
- در بررسی، پس از cleanup حدود ۷.۴GB حافظه آزاد بود؛ `mangosd` و sessionهای OpenCode دست‌نخورده ماندند.
- اگر امولاتور با PID اجرا شده، همان PID را kill کنید.

## Gradle daemon

- برای آزادسازی سریع حافظه: `./gradlew --stop`.
- build کش فعال است (`org.gradle.caching=true`, `org.gradle.parallel=true`) و حافظهٔ JVM روی `-Xmx2048m` تنظیم شده است.
- build اول ممکن است کند باشد؛ buildهای بعدی از cache استفاده می‌کنند.

## تست

در این مخزن `src/test` یا `src/androidTest` وجود ندارد. `./gradlew test` تستی اجرا نمی‌کند. برای جزئیات و پیشنهاد تست، [09_TESTING_AND_QA.md](09_TESTING_AND_QA.md) را ببینید.

## CI

هیچ workflow یا CI در این مخزن نیست. پروژهٔ اصلی `.github/workflows/android.yml` و gateهای `test lint assembleDebug` دارد؛ برای production باید همان مدل adopt شود.

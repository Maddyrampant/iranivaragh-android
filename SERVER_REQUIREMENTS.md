# الزامات سمت سرور برای اپ اندروید

این سند شکاف‌های قرارداد API `https://iraniyaragh.com/api/v1/` را از دید کلاینت اندروید جمع‌بندی می‌کند. شواهد runtime در تاریخ ۲۰۲۶-۱۲-۰۲ ثبت شده‌اند.

وضعیت فعلی اپ: کاتالوگ، جستجو و جزئیات محصول زنده؛ احراز هویت و جریان‌های تجاری mock. جزئیات در [docs/03_FEATURE_STATUS.md](docs/03_FEATURE_STATUS.md) و [docs/04_API_INTEGRATION.md](docs/04_API_INTEGRATION.md).

## ۱. احراز هویت Native (اولویت بالا)

### واقعیت فعلی

قرارداد Native در worktree جداگانهٔ پروژهٔ اصلی وجود دارد:

```text
/home/solo/development/app irani yaragh/Iraniyaragh-auth-contract
docs/AUTH_CONTRACT.md
apps/api/openapi.json
```

این قرارداد شامل موارد زیر است:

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

اما این مسیرها در OpenAPI مستقر (`Iraniyaragh-native-latest/apps/api/openapi.json`) وجود ندارند و طبق `docs/mobile/EXECUTION.md`، native auth روی `origin/main` مستقر نشده است. تست drift نیز «native auth remains disabled in deployed contract» را assert می‌کند.

**درخواست:** قرارداد Native را merge و روی production مستقر کنید، OpenAPI مستقر را به‌روز کنید و یک محیط staging برای تست contract بدهید.

### قرارداد مورد انتظار

- `client: "CUSTOMER_NATIVE_ANDROID"`.
- `instanceId` اجباری با ۳۲ بایت CSPRNG و base64url بدون padding، دقیقاً ۴۳ کاراکتر: `^[A-Za-z0-9_-]{43}$`.
- شمارهٔ موبایل canonical با پیشوند `+98`.
- کد OTP **شش رقم ASCII**؛ mock فعلی پنج رقم است و باید اصلاح شود.
- access token از نوع Bearer با عمر ۶۰۰ ثانیه.
- refresh token opaque در body؛ بدون کوکی، بدون CSRF، بدون Origin.
- پاسخ refresh، نشست چرخیده‌شده با access و refresh جدید.
- refresh یک‌بارمصرف؛ استفادهٔ مجدد باعث revoke کل family و خطای `AUTH_SESSION_REPLAYED` شود.
- logout idempotent با `200 {data:{}}` برای توکن ناشناخته/منقضی.
- خطاها JSON با `code` و `message`، نه HTML.
- `429 RATE_LIMITED` همراه `Retry-After` برای refresh.
- `deviceName` اختیاری، trimmed، بدون control character و حداکثر ۱۵۰ کاراکتر.

### معیار پذیرش

- OpenAPI مستقر شامل مسیرهای Native باشد.
- تست contract در برابر staging پاس شود.
- response refresh هیچ Set-Cookie نداشته باشد.
- replay و instance mismatch در تست reject شوند.

## ۲. کاتالوگ

### دسته‌بندی

مشکلات مشاهده‌شده:

- `GET /catalog/categories` پاسخ `{"data":{"items":[...]}}` با ۸ ریشه، `children` خالی و بعضی `image` برابر `null` می‌دهد.
- `GET /catalog/categories/tree` پاسخ `{"data":{"tree":[...]}}` با ۸ ریشه، `children` خالی و **بدون** `productCount` می‌دهد.
- دو endpoint شکل پاسخ و اطلاعات ناسازگار دارند؛ `meta` ندارند.

درخواست:

- یک شکل پاسخ canonical برای categories و tree تعیین و مستند کنید (ترجیحاً `{data:{items:[...]}}`).
- در tree، `children` واقعی با `id`, `nameFa`, `slug` و در صورت وجود `productCount` برگردانید.
- `parentId` و تصویر شاخص (`imageUrl` یا `media`) را در هر دو پاسخ یکسان کنید.
- `productCount` را در صورت ممکن برای همهٔ گره‌ها برگردانید.
- `null` بودن تصویر را با schema صریح nullable مستند کنید.

### برند

- `GET /catalog/brands` در runtime ۴۱ آیتم با `name`/`slug` می‌دهد.
- `nameFa`, `nameEn`, `originFa` (کشور سازنده) وجود ندارند.
- افزودن `logoUrl` یا media؛ کلاینت فعلی logo را نادیده می‌گیرد چون شکل آن مستند نیست.

### لیست محصولات

- `GET /catalog/products?page=1&perPage=48` در runtime ۳۹ محصول با `meta={page:1,perPage:48,total:39,pages:1}` داد.
- `perPage` حداکثر **۱۰۰** است؛ این سقف را در OpenAPI و خطاها صریح کنید.
- `minPrice`/`maxPrice`: واحد را صریح کنید (IRR). اپ فعلاً برای نمایش IRR را ÷۱۰ می‌کند.
- `available=true` باید بر اساس موجودی واقعی variantها فیلتر کند، نه فقط وضعیت محصول.
- `sortBy=newest` بر اساس `createdAt` معتبر ISO-8601 و با tie-breaker پایدار (`id`) باشد.
- `stockStatus` دقیق در سطح محصول یا variantهای سبک در لیست بدهید تا اپ برای تشخیص موجودی به درخواست اضافی نیاز نداشته باشد.
- `primaryMedia` کافی است، اما URL باید absolute یا قاعدهٔ root-relative مستند داشته باشد.

### جزئیات محصول

- `GET /catalog/products/{idOrSlug}` در runtime `stockStatus` سطح محصول را `null` داد.
- وضعیت مؤثر variantها را همراه جزئیات یا با یک endpoint batch بدهید؛ الان اپ `GET /inventory/public/availability` را جدا صدا می‌زند.
- برای محصول بدون قیمت قابل نمایش، `priceAvailable=false` یا معادل آن بدهید تا UI «استعلام قیمت» نشان دهد.
- `description` باید HTML امن یا متن ساده و مستند باشد؛ اپ فعلاً HTML را به متن مسطح تبدیل می‌کند.
- مشخصات فنی را به شکل آرایهٔ `{keyFa, valueFa}` یا `attributeValues` با نام نمایشی فارسی بدهید.
- تصاویر چند اندازه (حداقل 480/768/1200) با URL پایدار/CDN بدهید.
- اگر `salePrice`/`price`/`previousPrice` در سطح محصول و variant متفاوت‌اند، قاعدهٔ نمایش قیمت را مستند کنید؛ در runtime قیمت لیست و جزئیات متفاوت دیده شد.

### موجودی

- `GET /inventory/public/availability?variantIds=...` در runtime هم `{"items":[...]}` و هم شکل flat دیده شد.
- یک شکل پاسخ canonical با `{variantId,status}` بدهید و سقف تعداد شناسه در هر درخواست را مستند کنید.
- statusهای مجاز را ثابت نگه دارید: `IN_STOCK`, `LOW_STOCK`, `OUT_OF_STOCK`.
- اگر quantity یا سقف تعداد خرید لازم است، endpoint/فیلد جدا و معتبر بدهید؛ `stockQty` کلاینت ساختگی است.

### خانه و فروشگاه

مشکلات:

- `GET /catalog/homepage-hero` → `data.banners` (۳ آیتم) و `GET /catalog/homepage-banners` → ۴ آیتم؛ رابطهٔ این دو و قواعد ترتیب/نمایش مستند نیست.
- `GET /catalog/homepage-collections` → `data.config.{version,sections,updatedAt}`؛ schema سکشن‌ها در OpenAPI کامل نیست.
- `GET /catalog/shop` → `data.config.{hero,banners,sections,categoryIds,brandIds}`؛ شکل hero/sections مستند نیست.
- URL تصاویر root-relative (`/images/...webp`) است.

درخواست:

- schema کامل banner/hero/section/collection را در OpenAPI بدهید.
- مشخص کنید کدام endpoint منبع canonical صفحهٔ اصلی است و آیا collections با shop config تداخل دارد.
- قاعدهٔ URL تصویر (absolute یا root-relative) و host مبنا را ثابت کنید.
- برای هر سکشن، نوع، ترتیب، آیتم‌ها و لینک مقصد را مستند کنید.

### تماس و helper

- `GET /catalog/storefront-contacts` → ۳ لینک `{id,label,value,channel}`.
- `GET /catalog/storefront-helper` → `{"enabled":true}`.
- `channel`های مجاز و قالب `value` (تلفن/واتساپ/تلگرام/لینک) را مستند کنید.
- رفتار `enabled=false` و fallback را مشخص کنید.

### سرویس‌های خاموش/فعال

- `GET /returns/public/config` → `{"enabled":false}`. UI باید fail-closed باشد.
- `GET /custom-doors/visibility` → `{"enabled":true}`. این فقط visibility است، نه تضمین کامل بودن تعرفه/کاتالوگ.

## ۳. جستجو

- `GET /search/products` سقف واقعی `perPage=24` دارد. مقدار بیشتر خطای زیر می‌دهد:

```text
400 INVALID_REQUEST
perPage must not be greater than 24
```

- این سقف در OpenAPI مستند نیست و باید اضافه شود.
- پاسخ باید همیشه `products` (حتی خالی) و در صورت وجود `correctedQuery` برگرداند.
- `GET /search/suggest` در runtime `{"data":{"items":[product-like]}}` داد، اما schema/params کامل ندارد. مشخص کنید آیتم‌ها محصول‌اند یا suggestion و فیلدهای لازم را مستند کنید.
- `GET /search/popular` در runtime `{"data":{"queries":[...]}}` داد؛ schema و قاعدهٔ به‌روزرسانی مستند نیست.
- `POST /search/click` بدنهٔ مستند ندارد. بدنه، پاسخ و rate limit را مشخص کنید.
- حداقل/حداکثر طول query، رفتار query یک‌حرفی و نرمال‌سازی فارسی/عربی را مستند کنید.
- `sortBy=relevance` باید پایدار و دارای tie-breaker باشد.
- فیلدهای کارت محصول (تصویر، قیمت شروع، برند، موجودی) را در نتایج تضمین کنید.

## ۴. کارایی و پایداری

- زمان پاسخ هدف: کاتالوگ و جستجو زیر ۲ ثانیه در p95.
- در بررسی، بعضی درخواست‌ها `TLS connect error: unexpected eof` یا timeout دادند و بعد موفق شدند؛ پایداری اتصال و healthcheck عمومی لازم است.
- فعال‌سازی gzip/brotli و هدرهای `ETag`/`Cache-Control` برای categories، brands، homepage، shop و جزئیات.
- پشتیبانی از `If-None-Match` و `304` برای کاهش بار.
- پایداری صفحه‌بندی هنگام تغییر قیمت/موجودی با cursor یا sort ثانویه (`id`).
- خطاها همیشه JSON با `code` و `message` باشند، نه HTML.
- یکسان‌سازی envelope: اپ فعلاً `{"data": ...}` را انتظار دارد؛ پاسخ flat را مستند یا یکسان کنید.
- در صورت امکان endpoint سبک bootstrap برای دسته/برند/صفحهٔ اول، اما بدون حذف endpointهای مستقل.

## ۵. CORS و Origin

برای Native نیازی به CORS نیست و قرارداد Native نباید به Origin/CSRF وابسته باشد. اگر کلاینت مرورگری هم وجود دارد، دامنه‌های مجاز و تنظیمات CORS را جدا و مستند کنید.

## ۶. شکاف‌های مستندسازی OpenAPI

| مورد | وضعیت |
|---|---|
| `/auth/native/refresh`, `/auth/native/logout` | در worktree هست؛ در OpenAPI مستقر نیست |
| `catalog/categories` vs `categories/tree` | شکل و اطلاعات ناسازگار |
| brand `nameFa/nameEn/originFa/logo` | وجود ندارد |
| homepage hero/banners/collections | schema ناقص |
| catalog/shop config | schema ناقص |
| search/suggest | schema/params ناقص |
| search/popular | schema ناقص |
| search/click | بدنه مستند نشده |
| search `perPage` حداکثر ۲۴ | مستند نشده |
| catalog `perPage` حداکثر ۱۰۰ | باید صریح شود |
| availability envelope | دو شکل مشاهده شد |
| media URL root-relative | قاعده مستند نشده |

## ۷. چک‌لیست پذیرش سمت سرور

- [ ] native auth روی production مستقر و در OpenAPI مستقر ثبت شده است.
- [ ] `instanceId`، OTP شش‌رقمی، refresh rotation/replay و logout idempotent تست شده‌اند.
- [ ] categories/tree یک قرارداد canonical دارند و children/productCount واقعی برمی‌گردانند.
- [ ] brand فیلدهای نمایشی و logo را دارد.
- [ ] `perPage` و واحد پول در OpenAPI صریح‌اند.
- [ ] stockStatus یا availability batch در جزئیات/لیست کار می‌کند.
- [ ] homepage/shop schema کامل و URL تصویر قاعده‌مند است.
- [ ] search سقف ۲۴، suggest/popular/click کامل مستند و پایدارند.
- [ ] ETag/304 و پایداری صفحه‌بندی تست شده است.
- [ ] خطاها JSON، پایدار و قابل تشخیص‌اند.

# مدل داده، پول و نگاشت

## مدل‌های دامنه

مدل‌های اصلی در `data/Models.kt`:

- کاتالوگ: `Category`, `Brand`, `Product`, `ProductVariant`, `TechnicalSpec`, `StockStatus`.
- خرید: `CartItem`, `Order`, `OrderItemLine`, `OrderStatus`, `Invoice`, `CreditTransaction`.
- حساب: `UserProfile`, `Address`, `SessionDevice`, `AppNotification`, `NotificationCategory`.
- محتوا: `Article`, `Review`, `ReturnRequest`, `ReturnStatus`, `FaqItem`.
- درب سفارشی: `CustomDoorConfig`, `CustomDoorOrder`, `CustomDoorStage`, `GlassOption`, `ProfileColorOption`, `DoorHardwareAddon`.

مدل‌ها UI-oriented هستند و برای منطق تجاری production کافی نیستند. کلاینت اصلی مدل‌های دقیق‌تر با `AppResult` و state جداگانه دارد.

## پول

### قرارداد سرور

- واحد پول سرور: **IRR**.
- مقدار به‌صورت رشتهٔ عددی در `MoneyDto.amount` و `currency` می‌آید.
- `startingPrice`, `previousPrice`, `salePrice`, `price` همه `MoneyDto` هستند.
- مبالغ سبد/سفارش/فاکتور در قرارداد اصلی integer IRR هستند و totals فقط سمت سرور معتبرند.

### رفتار کلاینت نمونه

```kotlin
internal fun MoneyDto?.toToman(): Long? {
    val raw = this?.amount?.toLongOrNull() ?: return null
    return raw / 10L
}
```

- تقسیم بر ۱۰ فقط برای نمایش تومان است.
- مدل دامنه `Long` تومان نگه می‌دارد؛ برای مبالغ فعلی کاتالوگ امن است، اما مدل اصلی از رشتهٔ IRR/BigInteger-safe استفاده می‌کند.
- هیچ‌جا مبلغ به سرور فرستاده نمی‌شود؛ در checkout فقط مبالغ محلی محاسبه می‌شوند.
- `minPrice`/`maxPrice` فیلتر در UI تومان هستند، در حالی که API انتظار IRR دارد.

### قواعد مهندسی برای اتصال

1. در لایهٔ network/domain مقدار IRR را به‌صورت رشته یا BigInteger-safe نگه دارید.
2. تبدیل به تومان فقط در presentation انجام شود.
3. هیچ جمع/تخفیف/مالیات/اعتبار در کلاینت به‌عنوان مبلغ نهایی محاسبه نشود.
4. `pricePolicyRevision`, `quotedAt`, `version` پاسخ سبد/checkout را حفظ و برای تشخیص تغییر قیمت استفاده کنید.
5. برای نمایش قیمت variant، قرارداد باید مشخص کند `salePrice`/`price`/`previousPrice` در سطح variant و محصول چگونه ترکیب می‌شوند.

## نگاشت کاتالوگ

### دسته

- `name` → `nameFa`
- `seoDescription ?: seoIntro` → `subtitleFa`
- `children` → `subcategories` (فقط نام)
- `productCount` → `productCount`
- `image.bestUrl(480)` → `imageUrl`
- `parentId` نگه داشته نمی‌شود.

### برند

- `name` → `nameFa`
- `name` → `nameEn` (نام انگلیسی جدا وجود ندارد)
- `originFa = ""`
- `logo` نادیده گرفته می‌شود.

### محصول لیست

- `name.ifBlank { slug }` → `titleFa`
- `startingPrice.toToman()` → قیمت شروع
- `previousPrice.toToman()` → قیمت قبلی
- `stockStatus` → وضعیت
- `primaryMedia.bestUrl(480)` → تصویر کارت
- variant ساختگی `id_default` با `stockQty=99/1/0` ساخته می‌شود.
- `isFeatured=false`, `isNewArrival=false`, `isSpecialOffer = previous > price`
- `rating=0`, `reviewCount=0`, `description=""`, بدون مشخصات.

### محصول جزئیات

- `media` مرتب‌شده بر اساس `position`، انتخاب بهترین URL با هدف ۷۶۸، distinct.
- اگر media خالی باشد، `primaryMedia` جایگزین می‌شود.
- variantهای active نگه داشته می‌شوند؛ اگر هیچ active نبود، همه استفاده می‌شوند.
- `salePrice ?: price` → قیمت variant؛ fallback به `startingPrice`.
- `previousPrice` محصول به variant نسبت داده می‌شود.
- وضعیت variant از availability؛ اگر availability خالی و وضعیت محصول sellable باشد، از وضعیت محصول استفاده می‌شود.
- `stockQty` واقعی نیست: `IN_STOCK → 99`, `LOW_STOCK → 1`, بقیه `0`.
- `technicalSpecs` از attributeهای variant-axis با `attributeNameFa` و `optionLabelFa` ساخته می‌شود.
- `description` با `Html.fromHtml(...).toString()` مسطح می‌شود.
- `installationGuide`, `warranty` خالی هستند.
- `sku` از اولین variant گرفته می‌شود.
- `relatedProductIds` در repository جداگانه پر می‌شود.

## تصویر و media

`MediaDto.sources` شامل `url`, `width`, `height`, `type` است. تابع `bestUrl(targetWidth)` نزدیک‌ترین عرض را انتخاب می‌کند و اگر width معتبر نبود اولین source را برمی‌گرداند.

محدودیت‌ها:

- `kind` (IMAGE/VIDEO) فیلتر نمی‌شود.
- URLهای root-relative مثل `/images/foo.webp` نرمال نمی‌شوند.
- اگر URL نسبی به Coil داده شود، بدون base URL معتبر لود نمی‌شود.
- fallback بین تصاویر محلی و remote در `CatalogImage` انجام می‌شود، اما قرارداد production باید URL پایدار/CDN بدهد.

برای اتصال، از الگوی پروژهٔ اصلی استفاده کنید:

- absolute `http://` → `https://`
- `//host/path` → با scheme امن
- `/path` → با origin فروشگاه
- انتخاب source ترجیحی برای موبایل/دسکتاپ
- placeholder/error/retry و content description امن

## موجودی

- endpoint موجودی فقط `status` می‌دهد، نه quantity.
- statusهای شناخته‌شده: `IN_STOCK`, `LOW_STOCK`, `OUT_OF_STOCK`; ناشناخته → `UNKNOWN`.
- `UNKNOWN` غیرقابل فروش در نظر گرفته می‌شود.
- سبد نمونه از `stockQty` ساختگی برای سقف تعداد استفاده می‌کند؛ این عدد در production معتبر نیست.
- در قرارداد اصلی، availability/quote سرور باید مبنای قابل‌فروش بودن و سقف تعداد باشد.

## HTML و متن

- توضیحات محصول HTML است.
- `htmlToPlainText` با `Html.fromHtml(..., FROM_HTML_MODE_LEGACY)` کار می‌کند، `\u00A0` را فاصله می‌کند و فاصله‌های تکراری را جمع می‌کند.
- ساختار پاراگراف، لیست و جدول حفظ نمی‌شود.
- پروژهٔ اصلی از `AnnotatedString.fromHtml` پس از sanitize و حذف `<img>` استفاده می‌کند؛ همان الگو باید در اتصال به‌کار رود.
- هرگز HTML سرور را بدون sanitize در WebView یا متن اجرایی باز نکنید.

## ماندگاری

در این نمونه:

- هیچ Room، DataStore، فایل یا SharedPreferences استفاده نمی‌شود.
- `androidx.datastore:datastore-preferences` فقط dependency است.
- state با مرگ process از بین می‌رود.
- سبد، علاقه‌مندی، فیلترها، تم و ورود ماندگار نیستند.

در اتصال:

- کاتالوگ عمومی: Room + ETag/304 + TTL، مطابق `core:database` و `core:network`.
- تنظیمات/تم: DataStore.
- نشست: access در حافظه، refresh در Keystore-encrypted storage.
- pending commerce commands: جدول idempotency در Room.
- هیچ دادهٔ حساس در backup یا log قرار نگیرد.

## دادهٔ ساختگی و حریم خصوصی

`CatalogRepository` شامل نام، شمارهٔ موبایل، آدرس، کد اقتصادی/ملی، سفارش، فاکتور و اعتبار ساختگی است. این داده‌ها:

- نباید به production منتقل شوند.
- نباید با دادهٔ واقعی مشتری ترکیب شوند.
- باید قبل از انتشار حذف یا با fixture تست جدا شوند.
- در صورت نمایش در دمو، باید صریحاً «نمونه» برچسب بخورند.

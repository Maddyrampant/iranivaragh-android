# تست و تضمین کیفیت

## وضعیت فعلی

- هیچ تست unit، instrumentation یا UI در مخزن وجود ندارد.
- اعتبارسنجی انجام‌شده **دستی** روی امولاتور `Medium_Phone` و با `uiautomator`/logcat بوده است.
- هیچ CI، lint gate یا تست قرارداد وجود ندارد.
- موفقیت build به معنی صحت تجارت یا پرداخت نیست.

## شواهد اعتبارسنجی (۲۰۲۶-۱۲-۰۲)

### کاتالوگ

- `GET /catalog/categories` و `/catalog/brands` پاسخ ۲۰۰ دادند (حدود ۳ ثانیه).
- `GET /catalog/products?page=1&perPage=48` پاسخ ۲۰۰ با ۳۹ محصول، `meta.pages=1` و زمان حدود ۱.۳ ثانیه.
- خانه دسته‌ها را نشان داد: جک کابینت ۳ کالا، ریل کشو ۵ کالا، قفل کمد و کشو ۱ کالا؛ هیچ پیام خطایی نبود.
- فروشگاه «۳۹ محصول یافت شد» و کارت‌های واقعی با قیمت/موجودی نشان داد.

### جزئیات محصول

- درخواست جزئیات و `inventory/public/availability` پاسخ ۲۰۰ دادند.
- variantها، قیمت و موجودی نمایش داده شد.
- باگ شمارندهٔ گالری «۱ / ۰» مشاهده شد؛ علت استفاده از `product.images.size` بود که در دادهٔ زنده خالی است.
- اصلاح: `ProductDetailScreen.kt` حالا از `galleryCount` استفاده می‌کند؛ نتیجهٔ runtime «۱ / ۷» شد.
- نکته: قیمت لیست ۱۶٬۰۰۰ و جزئیات ۱۷٬۰۰۰ تومان مشاهده شد. این می‌تواند تفاوت قیمت variant باشد، اما قرارداد قیمت باید یکسان‌سازی شود و به‌عنوان باگ قطعی ثبت نشد.

### جستجو

- اولین تلاش با `perPage=60` خطای زیر داد:

```text
HTTP 400
INVALID_REQUEST
perPage must not be greater than 24
```

- اصلاح: مقدار پیش‌فرض `CatalogApi.searchProducts` به ۲۴ تغییر کرد و در `SERVER_REQUIREMENTS.md` مستند شد.
- جستجوی `elka` پس از اصلاح ۲۰۰ شد و ۵ نتیجهٔ درست (محصولات ELKA با قیمت) نمایش داده شد.
- یک بار جستجو با حرف اول ازدست‌رفته (`lka`) نتیجهٔ خالی داد؛ علت focus/تایپ بود، نه API. تایپ کاراکتربه‌کاراکتر `e,l,k,a` نتیجهٔ درست داد.

### خطای شبکه و partial

- سرور production گاهی timeout/TLS موقت می‌دهد.
- کاتالوگ طوری تغییر کرد که خطای محصولات، دسته/برند را حذف نکند: `productsFailed`.
- اگر محصولات خالی و failed باشند، UI خطای فارسی و retry نشان می‌دهد؛ اگر محصولات موجود باشند، محتوای سالم می‌ماند.

### build

- بیلد debug با workaround اسکریپت init موفق شد.
- APK نصب و اجرا شد.
- پس از تست، امولاتور/adb/Gradle daemonها بسته و حافظه آزاد شد.

## ماتریس تست دستی فعلی

| مورد | نتیجه |
|---|---|
| بیلد debug | موفق |
| نصب و launch | موفق |
| خانه با دادهٔ زنده | موفق |
| فروشگاه و شمارش محصولات | موفق |
| جستجوی معتبر | موفق |
| جستجوی خالی/کوتاه | بدون تست مستند |
| جزئیات محصول | موفق |
| گالری و شمارنده | موفق پس از اصلاح |
| موجودی variant | موفق |
| خطای سرور/partial | موفق در رفتار، بدون تست خودکار |
| سبد/تسویه/سفارش | فقط mock؛ تست پذیرش واقعی ندارد |
| auth | فقط mock؛ تست امنیتی ندارد |
| process death | تست نشده |
| rotation/configuration change | تست نشده |
| tablet/large screen | تست نشده |
| dark theme | تست بصری مستند نشده |
| RTL کامل | پیاده‌سازی شده؛ تست خودکار ندارد |

## شکاف‌های تست

### تست unit پیشنهادی

- `CatalogMapper`: money، stock، media، variant، HTML.
- `LiveCatalogRepository`: partial failure، page break، lookups retry، related failure.
- `AppViewModel`: loading/error/partial، debounce/cancel، detail request race، cart totals (فقط برای mock).
- `PersianFormatters`: اعداد، تومان، موبایل.
- URL normalization برای مسیرهای root-relative.
- auth: instanceId، token store، refresh single-flight، logout.
- cart/checkout: idempotency، price drift، merge.
- custom door: fail-closed، quote server-only.

### تست instrumentation پیشنهادی

- Home/Shop/Search/Product render با fixture deterministic.
- کلیک دسته → فروشگاه با فیلتر درست.
- جستجوی تایپ → cancel درست.
- جزئیات variant → قیمت/موجودی.
- back stack و bottom nav.
- dark/light و RTL.
- process death و restore (در صورت پیاده‌سازی).

### تست contract

- مقایسهٔ DTOهای کلاینت با `apps/api/openapi.json`.
- assert نبودن مسیرهای مستقرنشده در کلاینت production.
- search `perPage` سقف ۲۴.
- envelope و error shape.

## چک‌لیست پذیرش برای اتصال واقعی

### کاتالوگ

- [ ] خانه بدون hardcoded banner/article.
- [ ] فروشگاه فیلتر و صفحه‌بندی server-side.
- [ ] جستجو صفحه‌بندی و suggest/popular/click.
- [ ] جزئیات با variant/availability/reviews و HTML امن.
- [ ] حالت empty/error/partial و retry در همهٔ صفحات.

### حساب

- [ ] حذف پروفایل پیش‌فرض و کد آزمایشی.
- [ ] ورود با قرارداد native و ذخیرهٔ امن.
- [ ] logout/refresh/401/replay.
- [ ] wishlist و merge.

### تجارت

- [ ] سبد سرورمحور با version و quote.
- [ ] idempotency برای همهٔ commandها.
- [ ] checkout preview و مبلغ سرور.
- [ ] payment handoff و تأیید server-verified.
- [ ] سفارش/لغو/فاکتور واقعی.

### محتوا و خدمات

- [ ] دیدگاه با moderation.
- [ ] اعلان in-app واقعی؛ بدون ادعای push.
- [ ] مرجوعی gated by config.
- [ ] بلاگ و پشتیبانی واقعی.
- [ ] درب سفارشی با تعرفه و quote سرور.

## معیار خروج

- build و lint در CI سبز.
- تست‌های unit/contract/instrumentation حداقل برای مسیرهای حیاتی.
- هیچ صفحهٔ production از fixture محلی تغذیه نشود.
- شواهد تست با تاریخ و نسخهٔ commit ثبت شود.

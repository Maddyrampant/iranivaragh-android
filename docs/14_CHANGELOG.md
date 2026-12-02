# تغییرات

## 2026-12-02

### مستندات

- ایجاد `README.md` و مجموعهٔ `docs/` شامل scope، architecture، feature status، API integration، backend wiring، native auth، data/money، build، testing، security، release، operations، roadmap، changelog و decisions.
- ثبت صریح تفکیک live/mock و مسیر اتصال به پروژهٔ اصلی.
- ثبت شواهد probe API و runtime، از جمله ناسازگاری categories/tree، سقف search و نبود schema برای چند endpoint.

### اصلاحات کاتالوگ

- افزودن `ItemListData<T>` برای پشتیبانی از پاسخ `{"data":{"items":[...]}}` در categories/brands.
- افزودن `productsFailed` به `CatalogSnapshot` برای partial success.
- تغییر بارگذاری محصولات به `pageSize=48` با حداکثر ۱۰ صفحه؛ خطای صفحات بعدی باعث توقف بارگذاری می‌شود.
- حالت `ERROR` فقط وقتی کل لیست محصولات خالی و failed باشد؛ در غیر این صورت محتوای سالم حفظ می‌شود.
- پیام خطای فارسی «دریافت محصولات از سرور ناموفق بود. اتصال اینترنت را بررسی کنید.»

### اصلاحات UI و قرارداد

- رفع باگ شمارندهٔ گالری با استفاده از `galleryCount`؛ نتیجهٔ runtime از «۱ / ۰» به «۱ / ۷» تغییر کرد.
- کاهش `perPage` جستجو از ۶۰ به ۲۴ برای جلوگیری از `400 INVALID_REQUEST`.
- ثبت محدودیت واقعی ۲۴ در `SERVER_REQUIREMENTS.md`.

### زیرساخت و اعتبارسنجی

- ساخت `.gitignore` و حذف artifactهای build از ردیابی.
- commit اولیه: `3ed95dc Initial Android app with live catalog and search`.
- push به مخزن خصوصی `Maddyrampant/iranivaragh-android`.
- تست دستی روی `Medium_Phone`: خانه، دسته‌ها، فروشگاه ۳۹ محصول، جزئیات محصول، variant/availability، جستجوی `elka` با ۵ نتیجه.
- بیلد debug موفق پس از کنار گذاشتن موقت `/home/solo/.gradle/init.d/agon-mirror.gradle`.
- بستن امولاتور، adb و Gradle daemonها پس از تست.

### شناخته‌شده / باقی‌مانده

- auth و همهٔ جریان‌های تجاری mock هستند.
- native auth در قرارداد مستقر نیست.
- هیچ تست خودکاری وجود ندارد.
- URLهای root-relative تصویر normalize نمی‌شوند.
- featured/new arrival در mapper خالی می‌مانند.
- برای جزئیات به [03_FEATURE_STATUS.md](03_FEATURE_STATUS.md) و [11_RELEASE_READINESS.md](11_RELEASE_READINESS.md) مراجعه کنید.

## 2026-11-29 (نمونهٔ اولیه)

- نمونهٔ Compose با ۱۹ route: خانه، فروشگاه، جستجو، جزئیات محصول، سبد، تسویه، سفارش‌ها، ورود، حساب، علاقه‌مندی، درب سفارشی، جامعه، اعلان‌ها، دیدگاه، مرجوعی، اعتبار، فاکتور، بلاگ و پشتیبانی.
- کاتالوگ، جستجو و جزئیات محصول روی API production.
- بقیهٔ قابلیت‌ها با repository محلی و دادهٔ ساختگی.

# وضعیت امکانات

تاریخ مرجع بررسی: ۲۰۲۶-۱۲-۰۲. وضعیت «زنده» فقط برای مسیرهایی ثبت شده که درخواست واقعی به `https://iraniyaragh.com/api/v1/` و نتیجهٔ runtime داشته‌اند.

## خلاصه

| صفحه / قابلیت | وضعیت | دادهٔ زنده | دادهٔ محلی |
|---|---|---|---|
| خانه | partial | دسته‌ها، برندها، محصولات | بنرها، مقالات، توصیه‌ها |
| فروشگاه | partial | محصولات، دسته‌ها، برندها | فیلتر، مرتب‌سازی، صفحه‌بندی |
| جستجو | live (صفحهٔ اول) | `/search/products` | جستجوهای محبوب/اخیر |
| جزئیات محصول | live | جزئیات، موجودی، مرتبط | دیدگاه‌ها |
| علاقه‌مندی | mock | — | شناسه‌ها در حافظه |
| سبد خرید | mock | — | اقلام و کوپن ساختگی |
| تسویه/پرداخت | mock | — | ماشین حالت ساختگی |
| سفارش‌ها | mock | — | سفارش‌های نمونه |
| ورود/پروفایل | mock | — | OTP آزمایشی و پروفایل پیش‌فرض |
| اعتبار/فاکتور | mock | — | داده‌های نمونه |
| اعلان‌ها | mock | — | مرکز اعلان محلی |
| دیدگاه‌ها | mock | — | ثبت و نمایش محلی |
| مرجوعی | mock | — | درخواست محلی |
| مقاله/بلاگ | mock | — | سه مقالهٔ نمونه |
| درب سفارشی | mock | — | برآورد و گردش ساختگی |
| پشتیبانی/تنظیمات | mock | — | FAQ محلی، تم در حافظه |

## جزئیات هر حوزه

### خانه

پیاده‌شده:

- صفحهٔ اصلی با top bar، نوار وضعیت شبکه، refresh، بنر، دسته‌ها، برندها، پیشنهادها، محصولات و مقالات.
- دسته‌ها/برندها/محصولات از API واقعی.
- `vm.categories` همهٔ دسته‌های برگشتی (در بررسی: ۸ ریشه) را نمایش می‌دهد.
- refresh دستی و retry برای حالت خطا.

محدودیت‌ها:

- بنرهای صفحهٔ خانه hardcoded هستند و از `/catalog/homepage-hero` یا `/catalog/homepage-banners` نمی‌آیند.
- بخش featured/new arrival از `isFeatured`/`isNewArrival` مدل استفاده می‌کند، اما mapper لیست این دو را `false` می‌گذارد؛ بنابراین این ریل معمولاً خالی است. فقط `isSpecialOffer` بر اساس `previousPrice > startingPrice` پر می‌شود.
- توصیه‌ها با heuristic محلی بر اساس نام دسته ساخته می‌شوند، نه API.
- مقاله‌ها از fixture محلی هستند.
- `homepage-collections` و `/catalog/shop` مصرف نمی‌شوند.

### فروشگاه

پیاده‌شده:

- نمایش تعداد محصولات، گرید/لیست، جستجوی محلی، فیلتر دسته/زیردسته/برند/قیمت/موجودی/ویژگی و مرتب‌سازی.
- «نمایش بیشتر» با افزایش `shopPageLimit` و تأخیر ساختگی.
- retry کاتالوگ و حالت empty/error.

محدودیت‌ها:

- تمام فیلترها روی `allProducts` بارگذاری‌شده در کلاینت انجام می‌شوند؛ در بررسی، ۳۹ محصول در یک صفحه بارگذاری شد.
- `categoryId`, `brandId`, `minPrice`, `maxPrice`, `available`, `attributes` به سرور فرستاده نمی‌شوند.
- صفحه‌بندی واقعی سرور، cursor/stable sort و `catalog/shop` وجود ندارد.
- زیردسته‌ها از `children` دسته‌ها می‌آیند؛ دادهٔ فعلی children خالی دارد.
- قیمت فیلتر با واحد تومان است، در حالی که API قیمت را IRR می‌دهد.

### جستجو

پیاده‌شده:

- ورودی جستجو با debounce ۳۵۰ms، حداقل ۲ کاراکتر، clear، IME search.
- `GET /search/products` با `q`, `page=1`, `perPage=24`, `sortBy=relevance`.
- نمایش `correctedQuery`، حالت empty/error/loading، فیلتر موجودی و مرتب‌سازی محلی.
- جستجوهای اخیر در حافظه.

محدودیت‌ها:

- فقط صفحهٔ اول؛ هیچ pagination یا load more ندارد.
- `perPage` بیش از ۲۴ خطای `400 INVALID_REQUEST` می‌دهد.
- `search/suggest`, `search/popular`, `search/click` مصرف نمی‌شوند.
- «جستجوهای محبوب» از fixture محلی است.
- فیلتر/مرتب‌سازی روی همان ۲۴ نتیجهٔ اول اعمال می‌شود، نه کل نتایج.

### جزئیات محصول

پیاده‌شده:

- دریافت جزئیات با شناسه/اسلاگ.
- نمایش گالری media، عنوان، برند، دسته، قیمت، قیمت قبلی، تخفیف، variants، مشخصات فنی و توضیحات.
- دریافت موجودی variantها از `/inventory/public/availability` (حداکثر ۱۰۰ شناسه).
- دریافت محصولات مرتبط از همان دسته (۹ درخواست، حداکثر ۶ نمایش).
- گالری با شمارندهٔ «۱ / N» و selected بودن variant.
- دکمهٔ علاقه‌مندی و افزودن به سبد (محلی).

محدودیت‌ها:

- دیدگاه‌ها محلی هستند؛ API دیدگاه مصرف نمی‌شود.
- `installationGuide`, `warranty` و فیلدهای تفصیلی در DTO وجود ندارند یا خالی می‌مانند.
- موجودی واقعی تعداد نیست؛ `IN_STOCK → 99` و `LOW_STOCK → 1` برای امکان‌سنجی سبد استفاده می‌شود.
- HTML توضیحات با `Html.fromHtml(...).toString()` مسطح می‌شود؛ ساختار از بین می‌رود.
- قیمت variant از `salePrice ?: price` می‌آید و `previousPrice` محصول‌سطح است؛ ممکن است قیمت کارت لیست و جزئیات متفاوت دیده شود. این لزوماً خطا نیست، اما قرارداد قیمت variant باید یکسان شود.
- محصولات مرتبط فقط شناسه در مدل اصلی ذخیره می‌شوند و لیست جداگانه در state نگهداری می‌شود.

### علاقه‌مندی‌ها

- `wishlistIds` در `AppViewModel` و فقط در حافظه.
- toggle ساده بدون سرور، بدون merge بعد از login و بدون ماندگاری.
- API هدف: `GET/PUT /wishlist`, `POST /wishlist/merge`.

### سبد خرید

- `cartItems` در حافظه؛ افزودن/حذف/تغییر تعداد و سقف موجودی ساختگی.
- کوپن‌های `PRO10` و `IRAN1405` در کلاینت hardcode شده‌اند.
- هشدار تغییر قیمت/موجودی با simulation محلی.
- جمع‌ها، تخفیف، ارسال و اعتبار همه سمت کلاینت محاسبه می‌شوند.
- API هدف: `/guest-cart`, `/cart`, `/cart/lines`, `/cart/coupon`, `/cart/merge-guest`.

### تسویه و پرداخت

- آدرس‌ها، روش ارسال، بازهٔ تحویل و روش پرداخت محلی.
- ماشین حالت پرداخت ساختگی: handoff، success، pending، failed و price/stock changed.
- سفارش و فاکتور جدید بعد از «پرداخت موفق» به‌صورت محلی ساخته می‌شود.
- هیچ درگاه واقعی، callback، allowlist یا reconciliation وجود ندارد.
- API هدف: `/checkout/preview`, `/checkout`, `/orders/{orderId}/pay` و قرارداد Zarinpal.

### سفارش‌ها

- لیست، جزئیات، timeline، لغو و reorder با دادهٔ محلی.
- لغو فقط برای وضعیت `PROCESSING` و به‌صورت محلی.
- API هدف: `/orders`, `/orders/{id}`, `/orders/{id}/cancel`.

### ورود و پروفایل

- `userProfile` به‌صورت پیش‌فرض `isLoggedIn=true` با نام/شماره/کد اقتصادی ساختگی.
- `AuthScreen` کد ثابت `12345` را نمایش می‌دهد و هیچ درخواستی به سرور نمی‌فرستد.
- logout، session list و expired-session demo محلی هستند.
- API هدف: قرارداد native auth و `/customers/me`.

### اعتبار و فاکتور

- تراکنش‌های اعتبار، فاکتورها و مالیات نمونه در حافظه.
- کسر اعتبار در checkout محلی انجام می‌شود.
- دانلود PDF یا endpoint واقعی وجود ندارد.
- API هدف: `/customers/me/credit`, `/customers/me/invoices`, `/customers/me/invoices/{id}/pdf`.

### اعلان‌ها

- مرکز اعلان درون‌برنامه‌ای با خواندن/خواندن همه و deep link ساده.
- شمارندهٔ unread محلی.
- FCM، device token، push و تنظیمات سرور وجود ندارد.
- API هدف: `/notifications/me`, `/notifications/me/unread-count`, read/unread/read-all.

### دیدگاه‌ها

- نمایش و ثبت دیدگاه محلی؛ دیدگاه جدید بلافاصله نمایش داده می‌شود.
- تأیید خرید و moderation ساختگی است.
- API هدف: `/reviews/products/{slug}`, `/reviews/summaries`, `/reviews/products/{slug}/me`, `POST/PUT` دیدگاه.

### مرجوعی

- ثبت درخواست محلی با وضعیت `REVIEWING`.
- هیچ endpoint ثبت/پیگیری مرجوعی مشتری در قرارداد مستقر وجود ندارد.
- فقط `/returns/public/config` (در بررسی: `enabled=false`) و مسیر اعتبار `customers/me/credit/orders/{orderId}/returns` موجود است.

### مقاله/بلاگ

- سه مقالهٔ نمونه با تصویر و محصولات مرتبط محلی.
- API هدف: `/blog/posts`, `/blog/posts/{slug}`.
- در پروژهٔ اصلی، پوشش تصویر و HTML امن پیاده شده است؛ این نمونه باید همان الگو را بگیرد.

### درب سفارشی

- ویزارد ابعاد/نوع/شیشه/پروفیل/افزودنی، برآورد قیمت محلی، ثبت سفارش ساختگی، صدور پیش‌فاکتور ساختگی، تأیید و تسویه ساختگی.
- API هدف: `/custom-doors/visibility`, `/custom-doors/catalog`, `/custom-doors/quote-preview`, `/custom-door-orders` و substatusها.
- در بررسی، visibility=true بود، اما مدل/تعرفه production ممکن است seeded نباشد؛ UI باید fail-closed باشد.

### پشتیبانی و تنظیمات

- FAQ محلی، لینک‌های تماس محلی، تنظیمات تم/اعلان در حافظه.
- APIهای موجود: `/catalog/storefront-contacts`, `/catalog/storefront-helper`.
- تم با تغییر process از دست می‌رود؛ DataStore فقط dependency است و استفاده نمی‌شود.

## قابلیت‌های غایب

- Room/offline cache و ذخیره‌سازی پایدار.
- DataStore برای تم/ترجیحات.
- Hilt/DI.
- Paging 3.
- ETag/If-None-Match و 304.
- IdempotentRetryInterceptor و idempotency key.
- Keystore و refresh token rotation.
- FCM و App Links.
- CI، تست خودکار، lint gate و release signing.
- تحلیل، crash reporting و observability.

# نقشهٔ اتصال به بک‌اند و پروژهٔ اصلی

این سند پاسخ عملی به این پرسش است: «هر صفحهٔ این نمونه برای واقعی‌شدن به چه endpoint و چه کار کلاینتی نیاز دارد؟»

اصل حاکم: پروژهٔ اصلی از قبل کلاینت بومی ماژولار، قرارداد API، ذخیره‌سازی امن، سبد سرورمحور، پرداخت server-verified و تست دارد. راه درست، **پورت طراحی و جریان UI به `apps/mobile` و استفاده از repositoryهای موجود** است، نه کپی لایهٔ شبکه/تجارت این مخزن.

## مسیر پیشنهادی اتصال

### گزینهٔ A — پورت UI به کلاینت اصلی (توصیه‌شده)

1. این مخزن را به‌عنوان «مرجع طراحی» فریز کنید.
2. توکن‌ها، تایپوگرافی، فاصله‌ها و کامپوننت‌های بصری را به `core:designsystem` پروژهٔ اصلی منتقل کنید.
3. هر صفحه را داخل ماژول feature متناظر جایگزین کنید:
   - `HomeScreen` → `feature:home`
   - `ShopScreen` → `feature:shop`
   - `SearchScreen` → `feature:search`
   - `ProductDetailScreen` → `feature:product`
   - `CartScreen` → `feature:cart`
   - `CheckoutScreen` → `feature:checkout`
   - `OrdersScreen`/`OrderDetailScreen` → `feature:orders`
   - `AuthScreen` → `feature:auth`
   - `AccountScreen` → `feature:profile` / `feature:account`
   - `WishlistScreen` → `feature:wishlist`
   - `CustomDoorScreen` → `feature:doors`
   - `CommunityScreens`/`NotificationsScreen` → `feature:content` / `feature:account`
4. `AppViewModel` این مخزن را منتقل **نکنید**. هر feature باید `UiState`/`UiIntent` و repository موجود خودش را حفظ کند.
5. `CatalogApi`، DTOها و `NetworkModule` این مخزن را منتقل نکنید؛ `core:network` پروژهٔ اصلی منبع حقیقت است.
6. `CatalogRepository` محلی را حذف و داده‌های نمونه را با state سرور جایگزین کنید.
7. برای هر صفحه، ابتدا دادهٔ واقعی و حالت‌های خطا را وصل کنید، بعد جزئیات بصری را نهایی کنید.
8. تست‌های contract/UI پروژهٔ اصلی را برای کامپوننت‌های منتقل‌شده گسترش دهید.

### گزینهٔ B — نگه‌داشتن اپ مستقل

اگر اپ باید مستقل بماند:

- وابستگی به ماژول‌های پروژهٔ اصلی یا کپی کنترل‌شدهٔ `core:network`/`core:security` لازم است.
- هیچ endpoint جدیدی بدون قرارداد OpenAPI و تست نباید اختراع شود.
- منطق پول، سبد، پرداخت و auth باید دقیقاً با قرارداد اصلی هم‌راستا شود.
- هزینهٔ نگهداری دو کلاینت و ریسک واگرایی قرارداد بالاست.

## ماتریس اتصال

### خانه

| مورد | مقدار |
|---|---|
| وضعیت فعلی | دسته/برند/محصول زنده؛ بنر/مقاله/توصیه محلی |
| endpoint هدف | `GET /catalog/homepage-hero`, `GET /catalog/homepage-banners`, `GET /catalog/homepage-collections`, `GET /catalog/categories/tree`, `GET /catalog/products`, `GET /catalog/shop`, `GET /search/summaries` |
| ماژول اصلی | `feature:home` |
| کار لازم | بنرها را از hero/banners بخوانید؛ collections را به سکشن‌های محصول تبدیل کنید؛ featured/new arrival را از سرور یا sortBy بگیرید؛ مقاله را از `/blog/posts` بگیرید؛ توصیه را با قرارداد اصلی هم‌راستا کنید |
| نکات | URL تصاویر root-relative را normalize کنید؛ partial failure را حفظ کنید؛ ETag و 304 را از `core:network` بگیرید |
| پذیرش | بنر و href واقعی، collections قابل رندر، خالی‌بودن امن، بدون hardcoded banner/article |

### فروشگاه

| مورد | مقدار |
|---|---|
| وضعیت فعلی | کاتالوگ زنده؛ فیلتر/صفحه‌بندی محلی |
| endpoint هدف | `GET /catalog/shop`, `GET /catalog/categories/{id}/filters`, `GET /catalog/products` با `categoryId`, `brandId`, `minPrice`, `maxPrice`, `available`, `attributes`, `sortBy`, `sortDir`, `page`, `perPage`, `GET /reviews/summaries` |
| ماژول اصلی | `feature:shop`, `feature:catalog` |
| کار لازم | فیلترها را از endpoint فیلتر بگیرید؛ صفحه‌بندی سرور با Paging 3؛ قیمت را با واحد IRR بفرستید؛ attributeها را به شکل قرارداد بفرستید؛ sort پایدار |
| نکات | `perPage` حداکثر ۱۰۰ است؛ صفحه‌بندی فعلی کل کاتالوگ را پیش‌بارگذاری می‌کند و برای مقیاس مناسب نیست |
| پذیرش | تغییر فیلتر = درخواست سرور، بازگشت به صفحه قبل state را حفظ کند، empty/error/partial امن |

### جستجو

| مورد | مقدار |
|---|---|
| وضعیت فعلی | صفحهٔ اول `/search/products` با `perPage=24` |
| endpoint هدف | `GET /search/products` با Paging، `GET /search/suggest`, `GET /search/popular`, `POST /search/click`, `GET /reviews/summaries` |
| ماژول اصلی | `feature:search` |
| کار لازم | suggest را با debounce برای تایپ و products را برای submit؛ ثبت click؛ سقف ۲۴ را رعایت کنید؛ نتیجهٔ خالی و correctedQuery را حفظ کنید |
| نکات | `perPage > 24` خطای ۴۰۰ می‌دهد؛ بدنهٔ click در OpenAPI مستند نیست و باید از کلاینت اصلی گرفته شود |
| پذیرش | بدون خطای ۴۰۰، cancel درست jobها، analytics بدون PII، صفحه‌بندی نتایج |

### جزئیات محصول

| مورد | مقدار |
|---|---|
| وضعیت فعلی | جزئیات + availability + مرتبط زنده؛ دیدگاه محلی |
| endpoint هدف | `GET /catalog/products/{idOrSlug}`, `GET /inventory/public/availability`, `GET /reviews/products/{slug}`, `GET /reviews/products/{slug}/me`, `GET /reviews/summaries`, `POST /reviews/products/{slug}`, `GET /catalog/products?categoryId=...` |
| ماژول اصلی | `feature:product` |
| کار لازم | variant واقعی، موجودی واقعی، گالری media، دیدگاه و خلاصهٔ امتیاز، محصولات مرتبط قراردادی، HTML امن با `AnnotatedString.fromHtml` |
| نکات | `stockStatus` محصول `null` است؛ quantity واقعی از availability نمی‌آید و موجودی فقط status است؛ قیمت variant و previous باید یکسان‌سازی شود |
| پذیرش | انتخاب variant قیمت/موجودی را درست تغییر دهد، محصول ناموجود قابل افزودن نباشد، دیدگاه فقط بعد از moderation منتشر شود |

### علاقه‌مندی

| مورد | مقدار |
|---|---|
| وضعیت فعلی | شناسه‌ها در حافظه |
| endpoint هدف | `GET /wishlist`, `PUT /wishlist`, `POST /wishlist/merge` |
| ماژول اصلی | `feature:wishlist` |
| کار لازم | سبد مهمان محلی + merge بعد از login؛ optimistic update با rollback؛ همگام چنددستگاهی |
| پذیرش | ماندگاری بعد از restart/login، merge بدون تکرار، خطای شبکه بدون گم‌شدن state قبلی |

### احراز هویت و پروفایل

| مورد | مقدار |
|---|---|
| وضعیت فعلی | mock، کد `12345`، پروفایل پیش‌فرض واردشده |
| endpoint هدف | `POST /auth/customer/otp/request`, `POST /auth/customer/otp/verify`, `POST /auth/native/refresh`, `POST /auth/native/logout`, `GET /auth/me`, `GET /auth/sessions`, `DELETE /auth/sessions/{sessionId}`, `POST /auth/logout-all`, `GET/PUT/PATCH /customers/me`, `PUT /customers/me/addresses` |
| ماژول اصلی | `feature:auth`, `feature:profile`, `core:security` |
| کار لازم | `instanceId` پایدار ۴۳ کاراکتری، شماره canonical `+98...`، OTP شش‌رقمی، access در حافظه، refresh در Keystore، single-flight refresh، 401 handling |
| نکات | قرارداد در worktree احراز هویت وجود دارد ولی روی `origin/main` مستقر نیست؛ تا deploy، ورود واقعی را فعال نکنید |
| پذیرش | هیچ token در log/backup نباشد، replay family revoke شود، logout idempotent، process death مدیریت شود |

### سبد خرید

| مورد | مقدار |
|---|---|
| وضعیت فعلی | حافظه، کوپن hardcoded |
| endpoint هدف | `POST /guest-cart/session`, `GET /guest-cart`, `POST/PUT/DELETE /guest-cart/lines*`, `GET /cart`, `POST/PUT/DELETE /cart/lines*`, `PUT/DELETE /cart/coupon`, `POST /cart/merge-guest` |
| ماژول اصلی | `feature:cart` |
| کار لازم | شناسهٔ سرور، version، quote سرور، availability، قیمت تغییرکرده، merge بعد از login، coupon server-side |
| نکات | `Idempotency-Key` برای commandها لازم است؛ guest cart به CSRF/cookie proof نیاز دارد؛ جمع‌ها فقط از سرور |
| پذیرش | double-submit امن، quantity مطلق درست، تعارض قیمت/موجودی به کاربر نشان داده شود، merge تکرارنشدنی |

### تسویه و پرداخت

| مورد | مقدار |
|---|---|
| وضعیت فعلی | ماشین حالت ساختگی و ساخت سفارش محلی |
| endpoint هدف | `POST /checkout/preview`, `POST /checkout`, `POST /orders/{orderId}/pay`, callback زرین‌پال/App Link، `GET /orders/{id}` |
| ماژول اصلی | `feature:checkout`, `feature:orders`, `core:network` |
| کار لازم | preview سرور، انتخاب shipping quote، address قراردادی، idempotency، handoff امن، تأیید server-verified، reconciliation |
| نکات | پرداخت زنده تا تأیید پذیرش غیرفعال است؛ هرگز موفقیت پرداخت را از UI حدس نزنید |
| پذیرش | یک سفارش برای یک کلید، response گم‌شده recover شود، مبلغ فقط از سرور، callback جعلی رد شود |

### سفارش‌ها

| مورد | مقدار |
|---|---|
| وضعیت فعلی | دادهٔ نمونه، لغو محلی |
| endpoint هدف | `GET /orders`, `GET /orders/{id}`, `POST /orders/{id}/cancel`, `POST /orders/{orderId}/pay` |
| ماژول اصلی | `feature:orders` |
| کار لازم | صفحه‌بندی، وضعیت‌های سرور، دلیل لغو، timeline، لینک فاکتور |
| پذیرش | وضعیت و مبلغ با سرور یکی باشد، لغو غیرمجاز رد شود، reorder از دادهٔ واقعی |

### درب سفارشی

| مورد | مقدار |
|---|---|
| وضعیت فعلی | برآورد و گردش ساختگی |
| endpoint هدف | `GET /custom-doors/visibility`, `GET /custom-doors/catalog`, `POST /custom-doors/quote-preview`, `POST/GET /custom-door-orders`, drafts, `/{id}`, submit/accept/cancel/messages/files/payment |
| ماژول اصلی | `feature:doors` |
| کار لازم | fail-closed وقتی visibility/catalog خطا داد؛ قیمت فقط از quote سرور؛ مدل/متریال production؛ بارگذاری فایل و پیام؛ وضعیت‌های واقعی |
| نکات | تعرفهٔ production ممکن است seeded نباشد؛ endpoint فایل در قرارداد هست ولی کلاینت اصلی پیاده‌سازی نکرده؛ قیمت محلی نباید مبنای پرداخت شود |
| پذیرش | بدون کاتالوگ معتبر صفحه غیرفعال، quote سرور قبل از پرداخت، پیام/فایل قابل ردیابی |

### اعتبار و فاکتور

| مورد | مقدار |
|---|---|
| وضعیت فعلی | ledger و فاکتور نمونه، مالیات محاسبه‌شده در کلاینت |
| endpoint هدف | `GET /customers/me/credit`, `GET /customers/me/credit/orders/{orderId}/returns`, `GET /customers/me/invoices`, `GET /customers/me/invoices/{id}`, `POST/GET /customers/me/invoices/{id}/pdf`, `GET .../pdf/artifact` |
| ماژول اصلی | `feature:account` |
| کار لازم | نمایش ledger سرور، PDF، عدم محاسبهٔ مالیات/اعتبار در کلاینت |
| پذیرش | مبلغ با سرور، دسترسی فقط به فاکتور خود، PDF امن |

### اعلان‌ها

| مورد | مقدار |
|---|---|
| وضعیت فعلی | مرکز محلی |
| endpoint هدف | `GET /notifications/me`, `GET /notifications/me/unread-count`, `POST /notifications/me/{id}/read|unread`, `POST /notifications/me/read-all` |
| ماژول اصلی | `feature:account` / `feature:content` |
| کار لازم | unread واقعی، mark read idempotent، deep link معتبر |
| نکات | قرارداد FCM/device token و push وجود ندارد؛ فقط in-app center |
| پذیرش | شمارندهٔ درست، رفتار خواندن تکرارپذیر، بدون ادعای push |

### دیدگاه‌ها

| مورد | مقدار |
|---|---|
| وضعیت فعلی | ثبت و نمایش فوری محلی |
| endpoint هدف | `GET /reviews/products/{slug}`, `GET /reviews/summaries`, `GET /reviews/products/{slug}/me`, `POST /reviews/products/{slug}`, `PUT /reviews/mine/{id}` |
| ماژول اصلی | `feature:content` / `feature:product` |
| کار لازم | pending moderation، خرید تأییدشده، ویرایش دیدگاه خود، امتیاز خلاصه در کارت |
| پذیرش | دیدگاه جدید فوراً عمومی نشود، دیدگاه غیرمجاز رد شود |

### مرجوعی

| مورد | مقدار |
|---|---|
| وضعیت فعلی | ثبت محلی |
| endpoint هدف | `GET /returns/public/config` و مسیر اعتبار `GET /customers/me/credit/orders/{orderId}/returns` |
| ماژول اصلی | `feature:account` |
| کار لازم | گیت کردن UI با config؛ اگر config=false دکمه/فرم غیرفعال؛ عدم نمایش وضعیت ساختگی |
| نکات | ثبت/پیگیری مرجوعی مشتری در قرارداد مستقر نیست |
| پذیرش | fail-closed وقتی سرویس خاموش است، عدم ایجاد درخواست جعلی |

### مقاله/بلاگ

| مورد | مقدار |
|---|---|
| وضعیت فعلی | سه مقالهٔ نمونه |
| endpoint هدف | `GET /blog/posts`, `GET /blog/posts/{slug}` |
| ماژول اصلی | `feature:content` |
| کار لازم | لیست/جزئیات سرور، اسلاگ منتقل‌شده، HTML امن، تصویر normalize |
| پذیرش | بدون fixture، تصاویر و متن امن، صفحه‌بندی/empty |

### پشتیبانی و تنظیمات

| مورد | مقدار |
|---|---|
| وضعیت فعلی | FAQ و لینک محلی؛ تم در حافظه |
| endpoint هدف | `GET /catalog/storefront-contacts`, `GET /catalog/storefront-helper` |
| ماژول اصلی | `feature:account` / `core:datastore` |
| کار لازم | لینک تماس زنده با fallback امن؛ helper flag؛ ذخیرهٔ تم و ترجیحات در DataStore |
| نکات | تنظیمات push تا قرارداد FCM وجود ندارد نباید وعدهٔ واقعی بدهد |
| پذیرش | لینک نامعتبر نمایش داده نشود، تم بعد از restart حفظ شود |

## ترتیب اجرای پیشنهادی

1. **پایه:** انتقال design system و کامپوننت‌های مشترک؛ حذف fixtureهای کاتالوگ.
2. **کاتالوگ:** خانه/فروشگاه/جستجو/جزئیات روی repositoryهای اصلی؛ حفظ partial success و URL normalization.
3. **حساب:** auth native + profile + wishlist، فقط بعد از deploy قرارداد.
4. **تجارت:** سبد سرورمحور، checkout preview، سفارش؛ پرداخت زنده بعد از پذیرش.
5. **خدمات:** اعتبار/فاکتور/اعلان/دیدگاه/مرجوعی/بلاگ.
6. **درب سفارشی:** بعد از seed تعرفه و تکمیل فایل/پیام.
7. **سخت‌سازی:** تست، امنیت، release، مانیتورینگ.

## معیار خروج کلی

- هیچ صفحهٔ production از `CatalogRepository` محلی تغذیه نشود.
- هیچ مبلغ/موجودی/اعتبار در کلاینت به‌عنوان منبع حقیقت محاسبه نشود.
- هر command تجاری idempotent و server-verified باشد.
- هر صفحه حالت loading/empty/error/partial و retry واقعی داشته باشد.
- قرارداد مستقر، OpenAPI و کلاینت با تست drift هم‌راستا باشند.

# معماری کلاینت

## نمای کلی

این اپ یک پروژهٔ تک‌ماژولی Android است. UI با Compose ساخته شده، state در یک `ViewModel` مرکزی نگهداری می‌شود و فقط مسیر کاتالوگ/جستجو/جزئیات به شبکهٔ واقعی وصل است. سایر حوزه‌ها از دادهٔ محلی `CatalogRepository` تغذیه می‌شوند.

```text
┌──────────────────────────────────────────────────────────────┐
│ MainActivity / IraniyaraghApp                                │
│  - NavHost (Navigation Compose)                              │
│  - Scaffold + Bottom Navigation + Snackbar                   │
└──────────────────────────────┬───────────────────────────────┘
                               │ state / callbacks
┌──────────────────────────────▼───────────────────────────────┐
│ AppViewModel                                                 │
│  - catalogLoadState, networkStatus, products, categories     │
│  - search state, product detail state                        │
│  - cart, checkout, auth/profile, orders, wishlist, ...       │
└───────────────┬──────────────────────────────┬───────────────┘
                │ live                         │ local/mock
┌───────────────▼──────────────┐  ┌────────────▼───────────────┐
│ LiveCatalogRepository        │  │ CatalogRepository          │
│  - lookups cache in memory   │  │  - 15 product fixtures     │
│  - Mutex + supervisorScope   │  │  - orders, invoices, ...   │
└───────────────┬──────────────┘  └────────────────────────────┘
                │
┌───────────────▼──────────────────────────────────────────────┐
│ Retrofit CatalogApi → OkHttp → https://iraniyaragh.com/api/v1│
│  - kotlinx.serialization + ignoreUnknownKeys                 │
└──────────────────────────────────────────────────────────────┘
```

## پکیج‌ها و مسئولیت‌ها

| مسیر | مسئولیت |
|---|---|
| `MainActivity.kt` | راه‌اندازی Compose، RTL، تم، NavHost، تب‌های پایین |
| `viewmodel/AppViewModel.kt` | state مرکزی، بارگذاری کاتالوگ، جستجو، جزئیات، سبد، تسویه، auth mock و داده‌های محلی |
| `data/Models.kt` | مدل‌های دامنه: `Product`, `ProductVariant`, `Category`, `Brand`, `CartItem`, `Order`, `Invoice`, ... |
| `data/CatalogRepository.kt` | fixtureهای محلی محصولات، برندها، سفارش‌ها، فاکتورها، مقالات، دیدگاه‌ها و ... |
| `data/PersianFormatters.kt` | تبدیل اعداد فارسی/لاتین، فرمت قیمت و اعتبارسنجی شمارهٔ موبایل |
| `data/remote/ApiModels.kt` | DTOهای kotlinx.serialization و envelopeها |
| `data/remote/CatalogApi.kt` | تعریف endpointهای Retrofit |
| `data/remote/CatalogMapper.kt` | نگاشت DTO به مدل دامنه، پول، موجودی، تصویر و HTML |
| `data/remote/LiveCatalogRepository.kt` | هماهنگی درخواست‌ها، cache حافظه‌ای lookups، صفحه‌بندی و محصولات مرتبط |
| `data/remote/NetworkModule.kt` | Json، OkHttp، Retrofit و timeoutها |
| `ui/screens/` | صفحات Compose |
| `ui/components/` | کارت محصول، تصویر کاتالوگ، نشان برند و بوم نقشهٔ درب |
| `ui/theme/` | رنگ، تایپوگرافی وزیرمتن، شکل و تم روشن/تاریک |

## ناوبری

تب‌های اصلی: خانه، فروشگاه، جستجو، سبد خرید، حساب کاربری.

مسیرهای ثانویه:

```text
product/{productId}
custom_door
checkout
auth
orders/{initialTab}
custom_door_orders
order_detail/{orderId}
credit_invoices
notifications
wishlist
reviews/{productId}
returns
articles
article/{articleId}
settings
support
```

نکته‌ها:

- `LocalLayoutDirection = Rtl` در ریشه اعمال می‌شود؛ بنابراین ترتیب تب‌ها از راست به چپ است.
- انتخاب تب اصلی با `navigatePrimaryTab` و `saveState/restoreState` انجام می‌شود.
- نوار پایین فقط در پنج مسیر اصلی دیده می‌شود.
- صفحهٔ جزئیات با `productId` کار می‌کند و در دادهٔ زنده شناسهٔ محصول به endpoint `catalog/products/{idOrSlug}` فرستاده می‌شود.

## مدیریت state

- state با `mutableStateOf` و propertyهای `private set` در `AppViewModel` نگهداری می‌شود.
- هیچ `SavedStateHandle`، Room، DataStore یا فایل محلی برای state استفاده نمی‌شود؛ با مرگ process یا بستن اپ، سبد، ورود، فیلترها و تم از دست می‌روند.
- `networkStatus` یک enum داخلی است (`ONLINE`, `OFFLINE`, `SERVER_ERROR`) و از نتیجهٔ درخواست‌ها تنظیم می‌شود، نه از `ConnectivityManager`.
- `catalogLoadState` سه حالت `LOADING`, `READY`, `ERROR` دارد.
- خطای جستجو و جزئیات state جداگانه دارد تا خطای یک صفحه کل کاتالوگ را از بین نبرد.

## جریان بارگذاری کاتالوگ

```text
init → loadCatalog()
  ├─ if lookupsLoaded == false → fetchAndStoreLookups()
  │    ├─ async categories()  → cache in memory
  │    └─ async brands()      → cache in memory
  ├─ fetchProductItems()
  │    ├─ page=1, perPage=48
  │    ├─ pages = meta.pages.coerceAtMost(10)
  │    └─ pages 2..N → خطای هر صفحه → break
  ├─ map items با lookupهای موجود
  └─ snapshot(productsFailed)
```

رفتار خطا:

- خطای دریافت محصولات در `loadCatalog` گرفته می‌شود و `productsFailed=true` برمی‌گردد.
- اگر محصولات خالی و `productsFailed` باشد، `AppViewModel` وضعیت `ERROR` و پیام «دریافت محصولات از سرور ناموفق بود...» را نشان می‌دهد.
- اگر دسته‌ها/برندها خطا بدهند، `fetchAndStoreLookups` آن‌ها را خالی نگه می‌دارد و `lookupsLoaded=false` می‌ماند؛ در بارگذاری بعدی دوباره تلاش می‌شود.
- `retryCatalog()` محصولات را دوباره می‌گیرد; چون lookups معمولاً یک‌بار موفق شده‌اند، retry آن‌ها را تازه نمی‌کند.

## جریان جستجو

```text
onSearchQueryChange(q)
  ├─ cancel previous job
  ├─ q.length < 2 → clear results
  └─ delay(350ms) → performSearch(q)

submitSearchQuery(q)
  └─ performSearch(q) immediately (اگر طول >= 2)

performSearch
  └─ GET search/products?q=...&page=1&perPage=24&sortBy=relevance
```

- فیلتر «فقط موجود» و مرتب‌سازی روی نتایج همین صفحه به‌صورت محلی اعمال می‌شود.
- صفحه‌بندی جستجو وجود ندارد.
- پیشنهادهای محبوب از `CatalogRepository.popularSearches` می‌آیند، نه API.
- `correctedQuery` از پاسخ سرور خوانده می‌شود و به‌عنوان پیشنهاد اصلاح نمایش داده می‌شود.

## جریان جزئیات محصول

```text
loadProductDetail(idOrSlug)
  ├─ cancel previous request, set request id
  ├─ GET catalog/products/{idOrSlug}
  ├─ GET inventory/public/availability?variantIds=... (حداکثر ۱۰۰)
  │    └─ خطا → availability خالی، جزئیات حفظ می‌شود
  ├─ GET catalog/products?categoryId=...&perPage=9
  │    └─ take 6، حذف خود محصول، خطا → لیست خالی
  └─ map + cache در state
```

- `detailRequestId` از نمایش نتیجهٔ درخواست قدیمی بعد از تغییر محصول جلوگیری می‌کند.
- گالری از `imageUrls` (media) ساخته می‌شود؛ `galleryCount` حداقل ۱ است.
- توضیحات HTML با `Html.fromHtml(...).toString()` به متن ساده تبدیل می‌شود؛ ساختار پاراگراف/جدول حفظ نمی‌شود.

## هم‌زمانی

- `LiveCatalogRepository` یک `Mutex` دارد تا lookups هم‌زمان دوبار fetch نشوند.
- categories و brands با `supervisorScope` و `async` موازی گرفته می‌شوند.
- صفحات محصول به‌صورت ترتیبی گرفته می‌شوند (page 2 بعد از page 1) و سقف ۱۰ صفحه دارند.
- jobهای جستجو و جزئیات با تغییر ورودی cancel می‌شوند.

## تفاوت با معماری هدف پروژهٔ اصلی

کلاینت اصلی:

- ماژولار است: `core:{common,database,datastore,designsystem,model,network,security,testing,ui}` و `feature:{account,auth,cart,catalog,checkout,content,doors,home,orders,product,profile,search,shop,wishlist}`.
- از `UiState`/`UiIntent` و `AppResult<T>` (`Success`, `ApiError`, `Offline`, `Unknown`) استفاده می‌کند.
- Room/DataStore، Paging 3، Hilt، Navigation 3، ETag، retry idempotent و idempotency key دارد.
- refresh token را در حافظه/Keystore محافظت‌شده نگه می‌دارد و پرداخت را با مدل مالی server-verified انجام می‌دهد.

نتیجه: این مخزن برای **طراحی و اعتبارسنجی UI** مناسب است؛ منطق شبکه/امنیت/تجارت آن نباید به پروژهٔ اصلی کپی شود. مسیر پیشنهادی، پورت Composables و الگوهای بصری به ماژول‌های feature پروژهٔ اصلی و استفاده از repositoryهای موجود است.

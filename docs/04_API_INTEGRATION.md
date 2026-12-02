# یکپارچه‌سازی API

## محیط و پیکربندی

- Base URL در `app/build.gradle.kts`:

```kotlin
buildConfigField(
    "String",
    "API_BASE_URL",
    "\"https://iraniyaragh.com/api/v1/\"",
)
```

- دامنهٔ `api.iraniyaragh.com` در بررسی timeout داد؛ دامنهٔ معتبر `iraniyaragh.com` است.
- هیچ هدر احراز هویت، کوکی، CSRF یا `Idempotency-Key` در این نمونه ارسال نمی‌شود؛ فقط endpointهای عمومی مصرف می‌شوند.
- `NetworkModule` دارای timeout اتصال ۲۰s، خواندن/نوشتن ۳۵s و call ۵۰s است.
- `Json { ignoreUnknownKeys = true; explicitNulls = false; coerceInputValues = true }`.
- لاگ HTTP فقط در debug و در سطح `BASIC` فعال است.
- ETag/If-None-Match، gzip دستی، retry idempotent و cache دیسک در این نمونه وجود ندارد.

## endpointهای مصرف‌شده

| متد | مسیر | پارامترها | استفاده |
|---|---|---|---|
| GET | `catalog/categories` | — | lookups دسته‌ها |
| GET | `catalog/brands` | — | lookups برندها |
| GET | `catalog/products` | `page`, `perPage`, `categoryId`, `brandId`, `minPrice`, `maxPrice`, `available`, `sortBy`, `sortDir` | لیست و مرتبط‌ها؛ پارامتر `attributes` هنوز در کلاینت نیست |
| GET | `catalog/products/{idOrSlug}` | path | جزئیات |
| GET | `search/products` | `q`, `page`, `perPage`, `sortBy=relevance` | جستجو |
| GET | `inventory/public/availability` | `variantIds` (CSV) | موجودی variant |

## endpointهای موجود ولی مصرف‌نشده

این‌ها برای فاز اتصال مهم‌اند و در OpenAPI پروژهٔ اصلی وجود دارند:

- `catalog/categories/tree`
- `catalog/categories/{id}/filters`
- `catalog/homepage-hero`
- `catalog/homepage-banners`
- `catalog/homepage-collections`
- `catalog/shop`
- `search/suggest`
- `search/popular`
- `search/click`
- `catalog/storefront-contacts`
- `catalog/storefront-helper`
- `reviews/products/{slug}`
- `reviews/products/{slug}/me`
- `reviews/summaries`
- `blog/posts`, `blog/posts/{slug}`
- `/guest-cart*`, `/cart*`
- `/checkout*`, `/orders*`
- `/customers/me*`
- `/notifications/me*`
- `/custom-doors*`, `/custom-door-orders*`

## شکل پاسخ‌های مشاهده‌شده

### envelope

پاسخ‌های موفق کاتالوگ به‌صورت `{ "data": ... }` هستند. خطاها در بررسی به‌صورت JSON با `code`/`message` و کد HTTP برگشتند. اپ فقط envelope موفق را مدل کرده و خطای ساختاریافته را به exception تبدیل می‌کند.

### دسته‌ها

`GET /catalog/categories` در ۲۰۲۶-۱۲-۰۲:

```json
{
  "data": {
    "items": [
      {
        "id": "...",
        "name": "جک کابینت",
        "slug": "...",
        "parentId": null,
        "productCount": 3,
        "imageAssetId": "...",
        "imageAlt": "...",
        "image": { "sources": [ ... ] },
        "children": []
      }
    ]
  }
}
```

مشاهده: ۸ ریشه، مجموع `productCount` برابر ۳۹، children خالی، برخی تصویر دارند و برخی ندارند. هیچ `meta` ندارد.

`GET /catalog/categories/tree` (مصرف‌نشده) شکل دیگری دارد:

```json
{ "data": { "tree": [ { "id": "...", "name": "...", "children": [] } ] } }
```

در بررسی ۸ ریشه، children خالی و بدون `productCount` بود. این تفاوت باید در قرارداد یکسان شود.

### برندها

`GET /catalog/brands`:

```json
{
  "data": {
    "items": [
      {
        "id": "...",
        "name": "ART",
        "slug": "art",
        "productCount": 1,
        "imageAssetId": null,
        "image": null
      }
    ]
  }
}
```

مشاهده: ۴۱ برند. فیلدهای `nameFa`, `nameEn`, `originFa` وجود ندارند؛ mapper فعلی `name` را برای هر سه استفاده می‌کند. `logo` هم در DTO هست ولی در mapper نادیده گرفته می‌شود.

### لیست محصولات

`GET /catalog/products?page=1&perPage=48` در ۲۰۲۶-۱۲-۰۲:

```json
{
  "data": {
    "items": [
      {
        "id": "...",
        "name": "...",
        "slug": "...",
        "status": "PUBLISHED",
        "brandId": "...",
        "categoryId": "...",
        "createdAt": "2026-...",
        "updatedAt": "2026-...",
        "primaryMedia": { "sources": [ ... ] },
        "startingPrice": { "amount": "830000", "currency": "IRR" },
        "isStartingPrice": true,
        "previousPrice": null,
        "stockStatus": "IN_STOCK"
      }
    ],
    "meta": { "page": 1, "perPage": 48, "total": 39, "pages": 1 }
  }
}
```

مشاهده: ۳۹ محصول، یک صفحه. OpenAPI برای `perPage` حداکثر ۱۰۰ می‌دهد. اپ صفحه‌های بعدی را تا سقف ۱۰ صفحه و با `perPage=48` می‌گیرد.

### جزئیات محصول

`GET /catalog/products/{idOrSlug}`:

```json
{
  "data": {
    "product": {
      "id": "...",
      "name": "...",
      "slug": "...",
      "brandId": "...",
      "categoryId": "...",
      "primaryMedia": { ... },
      "stockStatus": null,
      "startingPrice": { "amount": "...", "currency": "IRR" },
      "previousPrice": null,
      "description": "<p>...</p>",
      "brand": { "id": "...", "name": "...", "slug": "..." },
      "category": { "id": "...", "name": "...", "slug": "..." },
      "variants": [
        {
          "id": "...",
          "sku": "...",
          "title": "...",
          "salePrice": { "amount": "...", "currency": "IRR" },
          "price": { "amount": "...", "currency": "IRR" },
          "isActive": true,
          "attributeValues": [
            {
              "attributeName": "...",
              "attributeNameFa": "رنگ",
              "optionLabel": "...",
              "optionLabelFa": "...",
              "isVariantAxis": true
            }
          ]
        }
      ],
      "media": [
        { "id": "...", "position": 0, "sources": [ ... ] }
      ]
    }
  }
}
```

مشاهده: `stockStatus` محصول در بررسی `null` بود؛ موجودی مؤثر از availability و variantها ساخته می‌شود. صدا/ویدیو در media ممکن است وجود داشته باشد و mapper فعلی فقط URL سالم را برمی‌دارد، بدون فیلتر kind.

### موجودی

`GET /inventory/public/availability?variantIds=id1,id2,...`:

```json
{ "data": { "items": [ { "variantId": "...", "status": "IN_STOCK" } ] } }
```

اپ هم این حالت و هم حالت flat `{ "items": [...] }` را می‌پذیرد. حداکثر ۱۰۰ شناسه در هر درخواست فرستاده می‌شود. مقادیر مشاهده‌شده: `IN_STOCK`, `LOW_STOCK`, `OUT_OF_STOCK`؛ هر مقدار ناشناخته `UNKNOWN` می‌شود.

### جستجو

`GET /search/products?q=elka&page=1&perPage=24&sortBy=relevance`:

```json
{
  "data": {
    "items": [ { ...ProductListItemDto... } ],
    "meta": { "page": 1, "perPage": 24, "total": 5, "pages": 1 },
    "correctedQuery": null,
    "degraded": false
  }
}
```

مشاهدهٔ مهم: `perPage` بیشتر از ۲۴:

```text
HTTP 400
{ "code": "INVALID_REQUEST", "message": "perPage must not be greater than 24" }
```

اپ روی ۲۴ تنظیم شد. OpenAPI این سقف را برای `/search/products` مستند نکرده است.

### پیشنهاد جستجو

`GET /search/suggest?q=elka` در بررسی ۲۰۰ و `{ "data": { "items": [ ... ] } }` برگرداند. آیتم‌ها شکل محصول لیست را داشتند. OpenAPI برای این endpoint schema پاسخ مشخصی ندارد و پارامترهای آن هم مستند نشده‌اند.

### جستجوهای محبوب

`GET /search/popular`:

```json
{ "data": { "queries": ["لولا", "ارام بند"] } }
```

### کلیک جستجو

`POST /search/click` در OpenAPI وجود دارد، اما بدنه/پارامترهای آن مستند نشده است. قبل از اتصال باید قرارداد و رفتار analytics از پروژهٔ اصلی خوانده شود.

### صفحهٔ خانه و فروشگاه

`GET /catalog/homepage-hero`:

```json
{ "data": { "banners": [
  {
    "id": "cabinet-hinge",
    "title": "...",
    "subtitle": "...",
    "ctaLabel": "...",
    "href": "/search",
    "imageAlt": "...",
    "desktopImage": { "url": "/images/...webp", "width": 1672, "height": 941 },
    "mobileImage": null
  }
] } }
```

`GET /catalog/homepage-banners` همان `banners` با ۴ آیتم برگرداند.

`GET /catalog/homepage-collections`:

```json
{ "data": { "config": {
  "version": 13,
  "sections": [ { "sortBy": "NEWEST", "categoryId": "..." } ],
  "updatedAt": "..."
} } }
```

`GET /catalog/shop`:

```json
{ "data": { "config": {
  "hero": [],
  "banners": [],
  "sections": [
    { "id": "categories", "kind": "categories", "title": "...", "enabled": true, "limit": 8, "categoryId": null, "productIds": [] },
    { "id": "offers", "kind": "offers", "title": "...", "enabled": true, "limit": 8, "categoryId": null, "productIds": [] }
  ],
  "categoryIds": [],
  "brandIds": []
} } }
```

تصاویر این endpointها **root-relative** هستند (`/images/...`)، در حالی که تصاویر محصولات معمولاً absolute هستند. mapper فعلی URL را نرمال نمی‌کند؛ قبل از مصرف این endpointها باید با origin ترکیب شود.

### پشتیبانی و تنظیمات فروشگاه

`GET /catalog/storefront-contacts`:

```json
{ "data": { "links": [
  { "id": "contact-phone", "label": "...", "value": "...", "channel": "phone" },
  { "id": "contact-whatsapp", "label": "...", "value": "...", "channel": "whatsapp" }
] } }
```

`GET /catalog/storefront-helper`:

```json
{ "data": { "enabled": true } }
```

`GET /returns/public/config` در بررسی:

```json
{ "data": { "enabled": false } }
```

`GET /custom-doors/visibility` در بررسی:

```json
{ "data": { "enabled": true } }
```

## نگاشت خطا

- `IOException` → `NetworkStatus.OFFLINE`
- سایر استثناها → `NetworkStatus.SERVER_ERROR`
- خطای محصولات در کاتالوگ → snapshot با `productsFailed=true`
- خطای availability → موجودی خالی و ادامهٔ نمایش جزئیات
- خطای محصولات مرتبط → لیست مرتبط خالی
- خطای categories/brands → lookups ناقص و تلاش دوباره در بارگذاری بعدی

## محدودیت‌های شناخته‌شدهٔ قرارداد

1. `/search/products` سقف ۲۴ را در OpenAPI ندارد.
2. `/search/suggest` و `/search/popular` schema پاسخ کامل ندارند.
3. `/search/click` بدنهٔ مستند ندارد.
4. `/catalog/categories` و `/catalog/categories/tree` شکل متفاوت و معانی متفاوت `children`/`productCount` دارند.
5. `/catalog/homepage-*` و `/catalog/shop` پاسخ schema ندارند.
6. `/catalog/brands` فیلدهای فارسی/انگلیسی/کشور و لوگو را ندارد.
7. `stockStatus` سطح محصول در جزئیات `null` است.
8. قیمت‌ها IRR هستند و conversion به تومان فقط نمایشی است.
9. هیچ ETag/304 در نمونه استفاده نمی‌شود؛ قرارداد اصلی دارد.
10. صفحه‌بندی catalog و search با cursor/stable sort تضمین نشده است.

درخواست‌های اصلاحی در [SERVER_REQUIREMENTS.md](../SERVER_REQUIREMENTS.md) آمده است.

# فهرست مستندات

این مجموعه برای دو مخاطب نوشته شده است:

1. توسعه‌دهنده‌ای که می‌خواهد همین نمونهٔ اندروید را اجرا، بررسی یا گسترش دهد.
2. توسعه‌دهنده‌ای که می‌خواهد طراحی و قابلیت‌های این نمونه را به کلاینت بومی پروژهٔ اصلی (`apps/mobile`) متصل کند.

## ترتیب پیشنهادی مطالعه

| سند | موضوع |
|---|---|
| [01_PRODUCT_AND_SCOPE.md](01_PRODUCT_AND_SCOPE.md) | دامنه، کاربران، اهداف و خارج از محدوده |
| [02_ARCHITECTURE.md](02_ARCHITECTURE.md) | لایه‌ها، پکیج‌ها، جریان state و ناوبری |
| [03_FEATURE_STATUS.md](03_FEATURE_STATUS.md) | چه چیزی زنده است و چه چیزی mock |
| [04_API_INTEGRATION.md](04_API_INTEGRATION.md) | endpointهای مصرف‌شده، شکل پاسخ‌ها و محدودیت‌ها |
| [05_BACKEND_WIRING.md](05_BACKEND_WIRING.md) | نقشهٔ اتصال هر صفحه به API و ماژول پروژهٔ اصلی |
| [06_NATIVE_AUTH.md](06_NATIVE_AUTH.md) | قرارداد ورود Native، وضعیت فعلی و شرایط فعال‌سازی |
| [07_DATA_AND_MONEY.md](07_DATA_AND_MONEY.md) | مدل داده، پول IRR/تومان، تصویر و موجودی |
| [08_BUILD_AND_ENVIRONMENT.md](08_BUILD_AND_ENVIRONMENT.md) | نسخه‌ها، بیلد، امولاتور و محدودیت حافظه |
| [09_TESTING_AND_QA.md](09_TESTING_AND_QA.md) | شواهد تست، ماتریس پذیرش و شکاف تست خودکار |
| [10_SECURITY.md](10_SECURITY.md) | مدل تهدید، ریسک‌های فعلی و الزامات production |
| [11_RELEASE_READINESS.md](11_RELEASE_READINESS.md) | چک‌لیست انتشار و مسدودکننده‌ها |
| [12_OPERATIONS_AND_TROUBLESHOOTING.md](12_OPERATIONS_AND_TROUBLESHOOTING.md) | پایداری سرور، خطاهای رایج و دستورهای عملیاتی |
| [13_ROADMAP.md](13_ROADMAP.md) | فازهای پیشنهادی تا انتشار |
| [14_CHANGELOG.md](14_CHANGELOG.md) | تاریخچهٔ کارهای انجام‌شده |
| [15_DECISIONS.md](15_DECISIONS.md) | ADRهای کلیدی |
| [SERVER_REQUIREMENTS.md](../SERVER_REQUIREMENTS.md) | درخواست‌ها و شکاف‌های سمت سرور |

## قواعد نگهداری

- هر تغییر در قرارداد API باید هم‌زمان در `04_API_INTEGRATION.md`، `SERVER_REQUIREMENTS.md` و در صورت نیاز `05_BACKEND_WIRING.md` منعکس شود.
- وضعیت «زنده» فقط وقتی ثبت می‌شود که درخواست واقعی به دامنهٔ production و نتیجهٔ runtime مستند شده باشد.
- وضعیت «mock» باید صریح بماند؛ موفقیت build به معنی موفقیت فروش یا پرداخت نیست.
- هیچ token، رمز production، شمارهٔ خصوصی یا دادهٔ مشتری واقعی در مستندات یا مخزن قرار نگیرد.
- تاریخ شواهد runtime و نسخهٔ کامیت باید در `09_TESTING_AND_QA.md` و `14_CHANGELOG.md` قابل ردیابی باشد.
- مسیرهای پروژهٔ اصلی در این مستندات، مسیر محیط توسعهٔ محلی هستند و بخشی از این مخزن نیستند.

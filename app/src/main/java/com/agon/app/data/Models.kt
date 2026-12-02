package com.agon.app.data

import androidx.annotation.DrawableRes

enum class ThemeMode(val labelFa: String) {
    SYSTEM("هماهنگ با سیستم"),
    LIGHT("روشن"),
    DARK("تیره"),
}

enum class NetworkStatus(val labelFa: String) {
    ONLINE("متصل به سرور"),
    WEAK("اتصال ضعیف اینترنت"),
    OFFLINE("حالت آفلاین (نمایش حافظه کش)"),
    SERVER_ERROR("خطای موقت سرور"),
}

enum class SortOption(val labelFa: String) {
    BEST_SELLING("پرفروش‌ترین"),
    CHEAPEST("ارزان‌ترین"),
    MOST_EXPENSIVE("گران‌ترین"),
    NEWEST("جدیدترین"),
    HIGHEST_DISCOUNT("بیشترین تخفیف"),
}

enum class StockStatus(val labelFa: String) {
    IN_STOCK("موجود در انبار"),
    LOW_STOCK("موجودی محدود"),
    OUT_OF_STOCK("ناموجود"),
    UNKNOWN("نامشخص"),
    ;

    val isSellable: Boolean get() = this == IN_STOCK || this == LOW_STOCK
}

data class Category(
    val id: String,
    val nameFa: String,
    val subtitleFa: String,
    @DrawableRes val imageRes: Int,
    val subcategories: List<String>,
    val productCount: Int,
    val imageUrl: String? = null,
)

data class Brand(
    val id: String,
    val nameFa: String,
    val nameEn: String,
    val originFa: String,
)

data class ProductVariant(
    val id: String,
    val labelFa: String,
    val colorNameFa: String,
    val colorHex: Long,
    val sizeSpec: String,
    val priceToman: Long,
    val previousPriceToman: Long? = null,
    val stockQty: Int,
    val isAvailable: Boolean = stockQty > 0,
)

data class TechnicalSpec(
    val keyFa: String,
    val valueFa: String,
)

data class Product(
    val id: String,
    val sku: String,
    val titleFa: String,
    val brandId: String,
    val brandFa: String,
    val categoryId: String,
    val categoryFa: String,
    val subcategoryFa: String,
    @DrawableRes val images: List<Int>,
    val variants: List<ProductVariant>,
    val rating: Float,
    val reviewCount: Int,
    val shortSpecFa: String,
    val descriptionFa: String,
    val installationGuideFa: String,
    val warrantyFa: String?,
    val technicalSpecs: List<TechnicalSpec>,
    val attributes: List<String>,
    val isFeatured: Boolean = false,
    val isNewArrival: Boolean = false,
    val isSpecialOffer: Boolean = false,
    val isCachedOffline: Boolean = true,
    val relatedProductIds: List<String> = emptyList(),
    val imageUrls: List<String> = emptyList(),
    val stockStatus: StockStatus = StockStatus.UNKNOWN,
    val priceAvailable: Boolean = true,
    val createdAt: String? = null,
) {
    val defaultVariant: ProductVariant get() = variants.firstOrNull { it.isAvailable } ?: variants.first()
    val minPrice: Long get() = variants.minOf { it.priceToman }
    val hasDiscount: Boolean get() = defaultVariant.previousPriceToman != null && defaultVariant.previousPriceToman!! > defaultVariant.priceToman
    val discountPercent: Int
        get() {
            val prev = defaultVariant.previousPriceToman ?: return 0
            if (prev <= defaultVariant.priceToman) return 0
            return (((prev - defaultVariant.priceToman) * 100) / prev).toInt()
        }
    val totalStock: Int get() = variants.sumOf { it.stockQty }
    val isAvailableOnline: Boolean
        get() = if (stockStatus != StockStatus.UNKNOWN) {
            stockStatus.isSellable
        } else {
            variants.any { it.isAvailable }
        }
}

data class CartItem(
    val id: String,
    val product: Product,
    val variant: ProductVariant,
    val quantity: Int,
    val priceWarningFa: String? = null,
    val stockWarningFa: String? = null,
) {
    val lineTotalToman: Long get() = variant.priceToman * quantity
}

// Custom Doors: فرملکس (Framelex) & دکوفیکس (Decofix)
enum class CustomDoorType(
    val titleFa: String,
    val codeEn: String,
    val subtitleFa: String,
    val minWidthMm: Int,
    val maxWidthMm: Int,
    val minHeightMm: Int,
    val maxHeightMm: Int,
    val baseSqmEstimateToman: Long,
) {
    FRAMELEX(
        titleFa = "درب فرملکس",
        codeEn = "Framelex",
        subtitleFa = "پروفیل آلومینیوم فوق باریک ویترینی با دید حداکثری شیشه",
        minWidthMm = 250,
        maxWidthMm = 900,
        minHeightMm = 350,
        maxHeightMm = 2400,
        baseSqmEstimateToman = 6_800_000L,
    ),
    DECOFIX(
        titleFa = "درب دکوفیکس",
        codeEn = "Decofix",
        subtitleFa = "پروفیل معماری مستحکم مناسب کمد، کلوزت و درب‌های بلند",
        minWidthMm = 300,
        maxWidthMm = 1100,
        minHeightMm = 400,
        maxHeightMm = 2600,
        baseSqmEstimateToman = 7_400_000L,
    ),
}

enum class DoorOpeningDirection(val labelFa: String) {
    LEFT("لولای چپ"),
    RIGHT("لولای راست"),
    TOP_LIFT("جک بالابازشو"),
    FIXED("ثابت دکوراتیو"),
}

data class GlassOption(
    val id: String,
    val nameFa: String,
    val thicknessMm: Int,
    val tintColorHex: Long,
    val isFluted: Boolean = false,
    val extraSqmToman: Long,
)

data class ProfileColorOption(
    val id: String,
    val nameFa: String,
    val profileSeriesFa: String,
    val colorHex: Long,
    val extraPerMeterToman: Long,
)

data class DoorHardwareAddon(
    val id: String,
    val nameFa: String,
    val pricePerDoorToman: Long,
)

data class CustomDoorConfig(
    val doorType: CustomDoorType = CustomDoorType.FRAMELEX,
    val modelNameFa: String = "مدل F-20 فریم‌باریک",
    val widthMm: Int = 450,
    val heightMm: Int = 900,
    val quantity: Int = 2,
    val openingDirection: DoorOpeningDirection = DoorOpeningDirection.RIGHT,
    val glassId: String = "smoked_bronze",
    val profileColorId: String = "matte_black",
    val selectedAddonIds: Set<String> = setOf("hinge_frame_soft"),
    val referenceNoteFa: String = "",
    val hasReferenceImage: Boolean = false,
    val referenceImageLabel: String? = null,
)

enum class CustomDoorStage(val stepIndex: Int, val labelFa: String) {
    SUBMITTED(0, "ثبت درخواست و بررسی فنی"),
    QUOTED(1, "صدور پیش‌فاکتور رسمی"),
    APPROVED(2, "تایید پیش‌فاکتور توسط مشتری"),
    SETTLED(3, "تسویه مالی"),
    IN_PRODUCTION(4, "در خط برش و مونتاژ"),
    DELIVERED(5, "ارسال و تحویل شده"),
}

data class CustomDoorOrder(
    val id: String,
    val orderNumber: String,
    val createdDateFa: String,
    val config: CustomDoorConfig,
    val stage: CustomDoorStage,
    val estimatedTotalToman: Long,
    val serverQuotedTotalToman: Long?,
    val quotationNoteFa: String?,
    val deliveryEstimateFa: String,
)

enum class OrderStatus(val labelFa: String) {
    PROCESSING("در حال آماده‌سازی در انبار"),
    SHIPPED("تحویل به باربری / پیک"),
    DELIVERED("تحویل داده شده"),
    CANCELLED("لغو شده"),
    PENDING_VERIFICATION("در انتظار تایید پرداخت"),
}

data class OrderItemLine(
    val productId: String,
    val titleFa: String,
    val variantFa: String,
    val quantity: Int,
    val unitPriceToman: Long,
    @DrawableRes val imageRes: Int,
)

data class Order(
    val id: String,
    val orderNumber: String,
    val dateFa: String,
    val status: OrderStatus,
    val items: List<OrderItemLine>,
    val subtotalToman: Long,
    val discountToman: Long,
    val shippingToman: Long,
    val creditUsedToman: Long,
    val totalPaidToman: Long,
    val paymentMethodFa: String,
    val trackingCode: String?,
    val addressSummaryFa: String,
    val shippingMethodFa: String,
    val timelineSteps: List<Pair<String, Boolean>>,
)

data class Address(
    val id: String,
    val titleFa: String,
    val recipientNameFa: String,
    val mobile: String,
    val provinceFa: String,
    val cityFa: String,
    val fullAddressFa: String,
    val postalCode: String,
    val isDefault: Boolean = false,
)

data class Invoice(
    val id: String,
    val invoiceNumber: String,
    val orderNumber: String,
    val dateFa: String,
    val amountToman: Long,
    val isPaid: Boolean,
    val isCustomDoor: Boolean,
    val taxToman: Long,
    val summaryFa: String,
)

data class CreditTransaction(
    val id: String,
    val titleFa: String,
    val dateFa: String,
    val amountToman: Long,
    val isCreditIncrease: Boolean,
    val referenceFa: String,
)

enum class NotificationCategory(val labelFa: String) {
    ALL("همه"),
    ORDERS("سفارش‌ها"),
    CUSTOM_DOORS("درب اختصاصی"),
    FINANCE("مالی و پرداخت"),
    PROMOTIONS("تخفیف‌ها"),
}

data class AppNotification(
    val id: String,
    val titleFa: String,
    val bodyFa: String,
    val timeFa: String,
    val category: NotificationCategory,
    val isRead: Boolean,
    val deepLinkRoute: String?,
)

data class Article(
    val id: String,
    val titleFa: String,
    val categoryFa: String,
    val readMinutes: Int,
    val dateFa: String,
    val summaryFa: String,
    val contentParagraphsFa: List<String>,
    @DrawableRes val imageRes: Int,
    val relatedProductIds: List<String>,
)

data class Review(
    val id: String,
    val productId: String,
    val authorFa: String,
    val roleBadgeFa: String,
    val dateFa: String,
    val rating: Int,
    val commentFa: String,
    val isVerifiedBuyer: Boolean,
    val helpfulCount: Int,
)

enum class ReturnStatus(val labelFa: String) {
    REVIEWING("در حال بررسی کارشناس"),
    APPROVED("تایید شده - در انتظار ارسال کالا"),
    REFUNDED("بازگشت وجه انجام شد"),
}

data class ReturnRequest(
    val id: String,
    val orderNumber: String,
    val productTitleFa: String,
    val reasonFa: String,
    val dateFa: String,
    val status: ReturnStatus,
    val refundAmountToman: Long,
)

data class SessionDevice(
    val id: String,
    val deviceNameFa: String,
    val locationFa: String,
    val lastActiveFa: String,
    val isCurrent: Boolean,
)

data class FaqItem(
    val id: String,
    val questionFa: String,
    val answerFa: String,
)

data class UserProfile(
    val isLoggedIn: Boolean = false,
    val fullNameFa: String = "کاربر مهمان",
    val mobile: String = "",
    val accountTypeFa: String = "مشتری عادی",
    val companyOrWorkshopFa: String = "",
    val nationalOrTaxId: String = "",
    val availableCreditToman: Long = 12_500_000L,
    val outstandingBalanceToman: Long = 0L,
)

enum class PaymentFlowState {
    IDLE,
    HANDOFF_GATEWAY,
    VERIFIED_SUCCESS,
    PENDING_VERIFICATION,
    FAILED_OR_CANCELLED,
    PRICE_OR_STOCK_CHANGED,
}

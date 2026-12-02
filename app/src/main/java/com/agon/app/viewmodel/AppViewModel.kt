package com.agon.app.viewmodel

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.agon.app.R
import com.agon.app.data.*
import com.agon.app.data.remote.LiveCatalogRepository
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class CatalogLoadState { LOADING, READY, ERROR }

class AppViewModel : ViewModel() {

    private val liveCatalog = LiveCatalogRepository()

    // Theme & Network / UI State Controls
    var themeMode by mutableStateOf(ThemeMode.SYSTEM)
        private set
    var networkStatus by mutableStateOf(NetworkStatus.ONLINE)
        private set
    var isHomeRefreshing by mutableStateOf(false)
        private set
    var catalogLoadState by mutableStateOf(CatalogLoadState.LOADING)
        private set
    var catalogErrorFa by mutableStateOf<String?>(null)
        private set

    // Notification Preferences
    var pushOrdersEnabled by mutableStateOf(true)
    var pushCustomDoorEnabled by mutableStateOf(true)
    var pushPromosEnabled by mutableStateOf(true)
    var smsAlertsEnabled by mutableStateOf(false)

    // Catalog
    var categories by mutableStateOf<List<Category>>(emptyList())
        private set
    var brands by mutableStateOf<List<Brand>>(emptyList())
        private set
    var allProducts by mutableStateOf<List<Product>>(emptyList())
        private set
    val articles: List<Article> = CatalogRepository.articles
    val faqs: List<FaqItem> = CatalogRepository.faqs

    private var catalogJob: Job? = null

    // Wishlist
    var wishlistIds by mutableStateOf(emptySet<String>())
        private set

    // Cart
    var cartItems by mutableStateOf<List<CartItem>>(emptyList())
        private set

    var appliedCouponCode by mutableStateOf<String?>(null)
        private set
    var couponErrorFa by mutableStateOf<String?>(null)
        private set
    var cartHasPriceOrStockWarning by mutableStateOf(false)
        private set

    val cartBadgeCount: Int get() = cartItems.size

    // Shop State
    var shopCategoryId by mutableStateOf<String?>(null)
    var shopSubcategory by mutableStateOf("همه")
    var shopSelectedBrandIds by mutableStateOf(setOf<String>())
    var shopOnlyInStock by mutableStateOf(false)
    var shopMinPriceToman by mutableStateOf(0L)
    var shopMaxPriceToman by mutableStateOf(20_000_000L)
    var shopSelectedAttributes by mutableStateOf(setOf<String>())
    var shopSortOption by mutableStateOf(SortOption.BEST_SELLING)
    var shopIsGridView by mutableStateOf(true)
    var shopPageLimit by mutableStateOf(8)
    var shopIsLoadingMore by mutableStateOf(false)
        private set

    // Search State
    var searchQuery by mutableStateOf("")
    var searchSortOption by mutableStateOf(SortOption.BEST_SELLING)
    var searchOnlyInStock by mutableStateOf(false)
    var searchResults by mutableStateOf<List<Product>>(emptyList())
        private set
    var searchLoading by mutableStateOf(false)
        private set
    var searchErrorFa by mutableStateOf<String?>(null)
        private set
    var searchCorrectedQuery by mutableStateOf<String?>(null)
        private set
    var recentSearches by mutableStateOf(
        listOf("لولا آرام بند", "ریل ساچمه ای ۴۵ سانت", "جک اونتوس")
    )
        private set
    private var searchJob: Job? = null

    // Product detail
    var detailProduct by mutableStateOf<Product?>(null)
        private set
    var detailRelatedProducts by mutableStateOf<List<Product>>(emptyList())
        private set
    var productDetailLoading by mutableStateOf(false)
        private set
    var productDetailErrorFa by mutableStateOf<String?>(null)
        private set
    private var detailJob: Job? = null
    private var detailRequestId: String? = null

    // Custom Door Configurator State
    var doorConfig by mutableStateOf(CustomDoorConfig())
    var doorWizardStep by mutableStateOf(0)
    var customDoorOrders by mutableStateOf(CatalogRepository.initialCustomDoorOrders)
        private set

    // Auth & Profile State
    var userProfile by mutableStateOf(
        UserProfile(
            isLoggedIn = true,
            fullNameFa = "مهندس امیرحسین رضایی",
            mobile = "09123456789",
            accountTypeFa = "نصاب و پیمانکار همکار",
            companyOrWorkshopFa = "کارگاه دکوراسیون افرا",
            nationalOrTaxId = "0018492014",
            availableCreditToman = 12_500_000L,
            outstandingBalanceToman = 0L,
        )
    )
        private set
    var authExpiredPrompt by mutableStateOf(false)

    // Orders, Addresses, Invoices, Credit, Notifications, Reviews, Returns, Sessions
    var orders by mutableStateOf(CatalogRepository.initialOrders)
        private set
    var addresses by mutableStateOf(CatalogRepository.initialAddresses)
        private set
    var invoices by mutableStateOf(CatalogRepository.initialInvoices)
        private set
    var creditTransactions by mutableStateOf(CatalogRepository.initialCreditTransactions)
        private set
    var notifications by mutableStateOf(CatalogRepository.initialNotifications)
        private set
    var reviews by mutableStateOf(CatalogRepository.initialReviews)
        private set
    var returnRequests by mutableStateOf(CatalogRepository.initialReturns)
        private set
    var sessions by mutableStateOf(CatalogRepository.initialSessions)
        private set

    // Checkout State
    var checkoutAddressId by mutableStateOf("addr1")
    var checkoutShippingId by mutableStateOf("express_tehran")
    var checkoutDeliverySlotFa by mutableStateOf("یکشنبه ۹ آذر • بازه ۹ تا ۱۳")
    var checkoutUseCredit by mutableStateOf(false)
    var checkoutPaymentMethodId by mutableStateOf("shaparak")
    var paymentFlowState by mutableStateOf(PaymentFlowState.IDLE)
    var lastCompletedOrderNumber by mutableStateOf<String?>(null)
    var lastPaymentRefCode by mutableStateOf<String?>(null)

    // Snackbar message helper
    var transientMessage by mutableStateOf<String?>(null)
        private set

    fun clearTransientMessage() {
        transientMessage = null
    }

    fun showMessage(msg: String) {
        transientMessage = msg
    }

    fun updateTheme(mode: ThemeMode) {
        themeMode = mode
    }

    fun updateNetworkStatus(status: NetworkStatus) {
        networkStatus = status
    }

    fun refreshHome() {
        loadCatalog(forceRefresh = true)
    }

    fun retryCatalog() {
        loadCatalog(forceRefresh = true)
    }

    private fun loadCatalog(forceRefresh: Boolean = false) {
        if (catalogJob?.isActive == true && !forceRefresh) return
        catalogJob?.cancel()
        catalogJob = viewModelScope.launch {
            isHomeRefreshing = true
            if (allProducts.isEmpty()) catalogLoadState = CatalogLoadState.LOADING
            catalogErrorFa = null
            try {
                val snapshot = liveCatalog.loadCatalog()
                categories = snapshot.categories
                brands = snapshot.brands
                allProducts = snapshot.products
                if (shopMaxPriceToman > 0 && snapshot.maxPriceToman > 0 &&
                    shopMaxPriceToman < snapshot.maxPriceToman
                ) {
                    shopMaxPriceToman = snapshot.maxPriceToman
                }
                if (snapshot.productsFailed && snapshot.products.isEmpty()) {
                    catalogLoadState = CatalogLoadState.ERROR
                    catalogErrorFa = "دریافت محصولات از سرور ناموفق بود. اتصال اینترنت را بررسی کنید."
                    networkStatus = NetworkStatus.SERVER_ERROR
                } else {
                    catalogLoadState = CatalogLoadState.READY
                    catalogErrorFa = null
                    networkStatus = NetworkStatus.ONLINE
                }
            } catch (error: Exception) {
                Log.e("AppViewModel", "loadCatalog failed", error)
                catalogLoadState = CatalogLoadState.ERROR
                catalogErrorFa = "دریافت کاتالوگ از سرور ناموفق بود. اتصال اینترنت را بررسی کنید."
                networkStatus = when (error) {
                    is IOException -> NetworkStatus.OFFLINE
                    else -> NetworkStatus.SERVER_ERROR
                }
            } finally {
                isHomeRefreshing = false
            }
        }
    }

    val recommendedProducts: List<Product>
        get() {
            val preferredIds = categories
                .filter { category ->
                    listOf("کمد", "لولا", "ریل", "دستگیره", "جک")
                        .any { category.nameFa.contains(it) }
                }
                .map { it.id }
                .toSet()
            val preferred = allProducts.filter { it.categoryId in preferredIds }
            return (preferred.ifEmpty { allProducts }).take(10)
        }

    // Wishlist
    fun toggleWishlist(productId: String) {
        wishlistIds = if (productId in wishlistIds) {
            showMessage("از علاقه‌مندی‌ها حذف شد")
            wishlistIds - productId
        } else {
            showMessage("به لیست علاقه‌مندی‌ها اضافه شد")
            wishlistIds + productId
        }
    }

    // Cart Operations
    fun addToCart(product: Product, variant: ProductVariant = product.defaultVariant, qty: Int = 1) {
        if (!variant.isAvailable || variant.stockQty <= 0) {
            showMessage("این تنوع در حال حاضر ناموجود است")
            return
        }
        val safeQty = qty.coerceIn(1, variant.stockQty)
        val existing = cartItems.find { it.product.id == product.id && it.variant.id == variant.id }
        cartItems = if (existing != null) {
            val newQty = (existing.quantity + safeQty).coerceAtMost(variant.stockQty)
            cartItems.map {
                if (it.id == existing.id) it.copy(quantity = newQty) else it
            }
        } else {
            cartItems + CartItem(
                id = "ci_${product.id}_${variant.id}",
                product = product,
                variant = variant,
                quantity = safeQty,
            )
        }
        showMessage("«${product.titleFa}» به سبد خرید اضافه شد")
    }

    fun updateCartQuantity(itemId: String, newQty: Int) {
        if (newQty <= 0) {
            removeFromCart(itemId)
            return
        }
        cartItems = cartItems.map { item ->
            if (item.id == itemId) {
                val maxStock = item.variant.stockQty.coerceAtLeast(1)
                val warning = if (newQty > maxStock) "حداکثر موجودی انبار ${maxStock.toPersian()} عدد است" else null
                item.copy(quantity = newQty.coerceAtMost(maxStock), stockWarningFa = warning)
            } else item
        }
    }

    fun removeFromCart(itemId: String) {
        cartItems = cartItems.filterNot { it.id == itemId }
    }

    fun applyCoupon(code: String) {
        val clean = code.trim().uppercase()
        when (clean) {
            "PRO10", "IRAN1405" -> {
                appliedCouponCode = clean
                couponErrorFa = null
                showMessage("کد تخفیف $clean با موفقیت اعمال شد")
            }
            "" -> {
                couponErrorFa = "لطفاً کد تخفیف را وارد کنید"
            }
            else -> {
                couponErrorFa = "کد تخفیف نامعتبر یا منقضی است (نمونه معتبر: PRO10 یا IRAN1405)"
            }
        }
    }

    fun removeCoupon() {
        appliedCouponCode = null
        couponErrorFa = null
    }

    fun simulateCartPriceStockChange() {
        cartHasPriceOrStockWarning = true
        cartItems = cartItems.mapIndexed { idx, item ->
            if (idx == 0) {
                item.copy(
                    priceWarningFa = "قیمت واحد در انبار مرکزی به‌روزرسانی شد",
                    stockWarningFa = "موجودی فعلی: ${item.variant.stockQty.toPersian()} عدد",
                )
            } else item
        }
    }

    fun acknowledgeCartWarnings() {
        cartHasPriceOrStockWarning = false
        cartItems = cartItems.map { it.copy(priceWarningFa = null, stockWarningFa = null) }
        showMessage("تغییرات سبد خرید تایید و همگام‌سازی شد")
    }

    fun cartSubtotal(): Long = cartItems.sumOf { it.lineTotalToman }

    fun cartProductSavings(): Long = cartItems.sumOf { item ->
        val prev = item.variant.previousPriceToman ?: item.variant.priceToman
        ((prev - item.variant.priceToman).coerceAtLeast(0L)) * item.quantity
    }

    fun cartCouponDiscount(): Long {
        val sub = cartSubtotal()
        return when (appliedCouponCode) {
            "PRO10" -> (sub * 10L) / 100L
            "IRAN1405" -> minOf(1_200_000L, (sub * 8L) / 100L)
            else -> 0L
        }
    }

    fun estimatedShipping(): Long {
        val sub = cartSubtotal()
        if (sub == 0L) return 0L
        return when (checkoutShippingId) {
            "pickup_warehouse" -> 0L
            "express_tehran" -> if (sub >= 10_000_000L) 0L else 280_000L
            else -> 420_000L
        }
    }

    fun cartFinalTotal(includeCredit: Boolean = false): Long {
        val afterCoupon = (cartSubtotal() - cartCouponDiscount()).coerceAtLeast(0L) + estimatedShipping()
        if (!includeCredit || !userProfile.isLoggedIn) return afterCoupon
        val usableCredit = minOf(userProfile.availableCreditToman, afterCoupon)
        return (afterCoupon - usableCredit).coerceAtLeast(0L)
    }

    // Shop Filtering & Sorting
    fun openCategoryInShop(categoryId: String?) {
        shopCategoryId = categoryId
        shopSubcategory = "همه"
        shopPageLimit = 10
    }

    fun clearAllShopFilters() {
        shopCategoryId = null
        shopSubcategory = "همه"
        shopSelectedBrandIds = emptySet()
        shopOnlyInStock = false
        shopMinPriceToman = 0L
        shopMaxPriceToman = 20_000_000L
        shopSelectedAttributes = emptySet()
    }

    fun activeShopFilterCount(): Int {
        var count = 0
        if (shopCategoryId != null) count++
        if (shopSubcategory != "همه") count++
        count += shopSelectedBrandIds.size
        if (shopOnlyInStock) count++
        if (shopMinPriceToman > 0L || shopMaxPriceToman < 20_000_000L) count++
        count += shopSelectedAttributes.size
        return count
    }

    fun filteredShopProducts(): List<Product> {
        val filtered = allProducts.filter { p ->
            val catOk = shopCategoryId == null || p.categoryId == shopCategoryId
            val subOk = shopSubcategory == "همه" || p.subcategoryFa == shopSubcategory
            val brandOk = shopSelectedBrandIds.isEmpty() || p.brandId in shopSelectedBrandIds
            val stockOk = !shopOnlyInStock || p.isAvailableOnline
            val priceOk = p.minPrice in shopMinPriceToman..shopMaxPriceToman
            val attrOk = shopSelectedAttributes.isEmpty() || shopSelectedAttributes.all { attr ->
                p.attributes.any { it.contains(attr) }
            }
            catOk && subOk && brandOk && stockOk && priceOk && attrOk
        }
        return sortProducts(filtered, shopSortOption)
    }

    fun loadMoreShopProducts() {
        viewModelScope.launch {
            shopIsLoadingMore = true
            delay(500)
            shopPageLimit += 8
            shopIsLoadingMore = false
        }
    }

    private fun sortProducts(list: List<Product>, sort: SortOption): List<Product> {
        return when (sort) {
            SortOption.BEST_SELLING -> list.sortedByDescending { it.reviewCount }
            SortOption.CHEAPEST -> list.sortedBy { it.minPrice }
            SortOption.MOST_EXPENSIVE -> list.sortedByDescending { it.minPrice }
            SortOption.NEWEST -> list.sortedWith(
                compareByDescending<Product> { it.createdAt.orEmpty() }
                    .thenByDescending { it.isNewArrival },
            )
            SortOption.HIGHEST_DISCOUNT -> list.sortedByDescending { it.discountPercent }
        }
    }

    // Smart Search
    fun onSearchQueryChange(query: String) {
        searchQuery = query
        searchJob?.cancel()
        val clean = query.trim()
        if (clean.length < 2) {
            searchLoading = false
            searchResults = emptyList()
            searchErrorFa = null
            searchCorrectedQuery = null
            return
        }
        searchJob = viewModelScope.launch {
            delay(350)
            performSearch(clean)
        }
    }

    fun submitSearchQuery(q: String) {
        val clean = q.trim()
        searchQuery = clean
        searchJob?.cancel()
        if (clean.length >= 2) {
            recentSearches = (listOf(clean) + recentSearches.filterNot { it == clean }).take(6)
            searchJob = viewModelScope.launch { performSearch(clean) }
        } else {
            searchResults = emptyList()
            searchLoading = false
            searchErrorFa = null
            searchCorrectedQuery = null
        }
    }

    private suspend fun performSearch(query: String) {
        searchLoading = true
        searchErrorFa = null
        try {
            val snapshot = liveCatalog.search(query)
            searchResults = snapshot.products
            searchCorrectedQuery = snapshot.correctedQuery
            networkStatus = NetworkStatus.ONLINE
        } catch (error: Exception) {
            Log.e("AppViewModel", "search failed", error)
            searchResults = emptyList()
            searchCorrectedQuery = null
            searchErrorFa = "جستجو در سرور انجام نشد. دوباره تلاش کنید."
            networkStatus = when (error) {
                is IOException -> NetworkStatus.OFFLINE
                else -> NetworkStatus.SERVER_ERROR
            }
        } finally {
            searchLoading = false
        }
    }

    fun removeRecentSearch(q: String) {
        recentSearches = recentSearches.filterNot { it == q }
    }

    fun suggestedTypoCorrection(): String? {
        val corrected = searchCorrectedQuery ?: return null
        return corrected.takeIf { it.trim() != searchQuery.trim() }
    }

    val visibleSearchResults: List<Product>
        get() {
            val filtered = searchResults.filter { !searchOnlyInStock || it.isAvailableOnline }
            return sortProducts(filtered, searchSortOption)
        }

    // Product detail
    fun loadProductDetail(idOrSlug: String) {
        if (detailProduct?.id == idOrSlug && productDetailErrorFa == null) return
        detailRequestId = idOrSlug
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            productDetailLoading = true
            productDetailErrorFa = null
            detailProduct = null
            detailRelatedProducts = emptyList()
            try {
                val snapshot = liveCatalog.productDetail(idOrSlug)
                if (detailRequestId != idOrSlug) return@launch
                detailProduct = snapshot.product
                detailRelatedProducts = snapshot.relatedProducts
                networkStatus = NetworkStatus.ONLINE
            } catch (error: Exception) {
                if (detailRequestId != idOrSlug) return@launch
                Log.e("AppViewModel", "loadProductDetail failed", error)
                productDetailErrorFa = "جزئیات محصول از سرور دریافت نشد."
                networkStatus = when (error) {
                    is IOException -> NetworkStatus.OFFLINE
                    else -> NetworkStatus.SERVER_ERROR
                }
            } finally {
                if (detailRequestId == idOrSlug) productDetailLoading = false
            }
        }
    }

    // Custom Door Calculations & Submission
    fun estimateCustomDoorUnitToman(cfg: CustomDoorConfig = doorConfig): Long {
        val areaSqm = (cfg.widthMm / 1000.0) * (cfg.heightMm / 1000.0)
        val perimeterMeters = ((cfg.widthMm + cfg.heightMm) * 2) / 1000.0
        val glass = CatalogRepository.glassOptions.find { it.id == cfg.glassId } ?: CatalogRepository.glassOptions.first()
        val profile = CatalogRepository.profileColors.find { it.id == cfg.profileColorId } ?: CatalogRepository.profileColors.first()
        val addonsTotal = CatalogRepository.doorHardwareAddons
            .filter { it.id in cfg.selectedAddonIds }
            .sumOf { it.pricePerDoorToman }

        val baseDoor = (areaSqm * (cfg.doorType.baseSqmEstimateToman + glass.extraSqmToman)).toLong()
        val frameCost = (perimeterMeters * profile.extraPerMeterToman).toLong()
        val raw = baseDoor + frameCost + addonsTotal
        // Round to nearest 50,000 Toman
        return ((raw + 25_000L) / 50_000L) * 50_000L
    }

    fun estimateCustomDoorTotalToman(cfg: CustomDoorConfig = doorConfig): Long {
        return estimateCustomDoorUnitToman(cfg) * cfg.quantity.coerceAtLeast(1)
    }

    fun submitCustomDoorRequest(): CustomDoorOrder? {
        if (networkStatus == NetworkStatus.OFFLINE) {
            showMessage("برای ثبت سفارش اختصاصی اتصال اینترنت مورد نیاز است")
            return null
        }
        val est = estimateCustomDoorTotalToman(doorConfig)
        val newOrder = CustomDoorOrder(
            id = "cdo_${System.currentTimeMillis()}",
            orderNumber = "IY-CD-1405-${(820..999).random()}",
            createdDateFa = "۱۴۰۵/۰۹/۰۷",
            config = doorConfig,
            stage = CustomDoorStage.SUBMITTED,
            estimatedTotalToman = est,
            serverQuotedTotalToman = null,
            quotationNoteFa = "درخواست با موفقیت ثبت شد. کارشناس فنی پس از بررسی نقشه برش و لولاها، پیش‌فاکتور قطعی را صادر خواهد کرد.",
            deliveryEstimateFa = "پس از تایید پیش‌فاکتور اعلام می‌شود (بدون نیاز به بیعانه)",
        )
        customDoorOrders = listOf(newOrder) + customDoorOrders
        notifications = listOf(
            AppNotification(
                id = "n_${System.currentTimeMillis()}",
                titleFa = "ثبت درخواست درب اختصاصی ${newOrder.orderNumber}",
                bodyFa = "سفارش ${doorConfig.quantity.toPersian()} لنگه ${doorConfig.doorType.titleFa} با ابعاد ${doorConfig.widthMm.toPersian()}×${doorConfig.heightMm.toPersian()} میلی‌متر ثبت شد.",
                timeFa = "هم‌اکنون",
                category = NotificationCategory.CUSTOM_DOORS,
                isRead = false,
                deepLinkRoute = "custom_door_orders",
            )
        ) + notifications
        doorWizardStep = 0
        return newOrder
    }

    fun simulateQuoteIssued(orderId: String) {
        customDoorOrders = customDoorOrders.map { ord ->
            if (ord.id == orderId && ord.stage == CustomDoorStage.SUBMITTED) {
                val quoted = (ord.estimatedTotalToman * 97L) / 100L
                ord.copy(
                    stage = CustomDoorStage.QUOTED,
                    serverQuotedTotalToman = quoted,
                    quotationNoteFa = "پیش‌فاکتور رسمی توسط واحد مهندسی ایرانی یراق بررسی و تایید شد.",
                    deliveryEstimateFa = "۵ روز کاری پس از تایید و تسویه",
                )
            } else ord
        }
        showMessage("پیش‌فاکتور سرور صادر شد و آماده تایید است")
    }

    fun approveCustomDoorQuote(orderId: String) {
        customDoorOrders = customDoorOrders.map { ord ->
            if (ord.id == orderId && ord.stage == CustomDoorStage.QUOTED) {
                ord.copy(stage = CustomDoorStage.APPROVED)
            } else ord
        }
        showMessage("پیش‌فاکتور تایید شد؛ اکنون می‌توانید تسویه کنید")
    }

    fun settleCustomDoorOrder(orderId: String) {
        if (networkStatus == NetworkStatus.OFFLINE) {
            showMessage("امکان پرداخت در حالت آفلاین وجود ندارد")
            return
        }
        customDoorOrders = customDoorOrders.map { ord ->
            if (ord.id == orderId && (ord.stage == CustomDoorStage.APPROVED || ord.stage == CustomDoorStage.QUOTED)) {
                ord.copy(stage = CustomDoorStage.IN_PRODUCTION)
            } else ord
        }
        showMessage("تسویه با موفقیت تایید شد و سفارش وارد خط تولید گردید")
    }

    // Checkout & Payment State Machine
    fun startGatewayHandoff(outcome: PaymentFlowState) {
        if (networkStatus == NetworkStatus.OFFLINE) {
            showMessage("امکان نهایی‌سازی سفارش یا پرداخت در حالت آفلاین وجود ندارد")
            return
        }
        viewModelScope.launch {
            paymentFlowState = PaymentFlowState.HANDOFF_GATEWAY
            delay(1400)
            when (outcome) {
                PaymentFlowState.VERIFIED_SUCCESS -> {
                    finalizeVerifiedOrder()
                    paymentFlowState = PaymentFlowState.VERIFIED_SUCCESS
                }
                PaymentFlowState.PENDING_VERIFICATION -> {
                    lastPaymentRefCode = "SHP-${(100400..999999).random()}"
                    paymentFlowState = PaymentFlowState.PENDING_VERIFICATION
                }
                PaymentFlowState.FAILED_OR_CANCELLED -> {
                    paymentFlowState = PaymentFlowState.FAILED_OR_CANCELLED
                }
                PaymentFlowState.PRICE_OR_STOCK_CHANGED -> {
                    simulateCartPriceStockChange()
                    paymentFlowState = PaymentFlowState.PRICE_OR_STOCK_CHANGED
                }
                else -> paymentFlowState = PaymentFlowState.IDLE
            }
        }
    }

    fun verifyPendingPayment() {
        viewModelScope.launch {
            paymentFlowState = PaymentFlowState.HANDOFF_GATEWAY
            delay(900)
            finalizeVerifiedOrder()
            paymentFlowState = PaymentFlowState.VERIFIED_SUCCESS
        }
    }

    private fun finalizeVerifiedOrder() {
        val addr = addresses.find { it.id == checkoutAddressId } ?: addresses.first()
        val sub = cartSubtotal()
        val couponDisc = cartCouponDiscount()
        val ship = estimatedShipping()
        val afterDisc = (sub - couponDisc + ship).coerceAtLeast(0L)
        val creditUsed = if (checkoutUseCredit) minOf(userProfile.availableCreditToman, afterDisc) else 0L
        val paid = (afterDisc - creditUsed).coerceAtLeast(0L)
        val orderNum = "IY-1405-${(5001..5999).random()}"
        val refCode = "SHP-${(220100..989999).random()}"

        val newOrder = Order(
            id = "ord_${System.currentTimeMillis()}",
            orderNumber = orderNum,
            dateFa = "۱۴۰۵/۰۹/۰۷",
            status = OrderStatus.PROCESSING,
            items = cartItems.map {
                OrderItemLine(
                    productId = it.product.id,
                    titleFa = it.product.titleFa,
                    variantFa = it.variant.labelFa,
                    quantity = it.quantity,
                    unitPriceToman = it.variant.priceToman,
                    imageRes = it.product.images.firstOrNull() ?: R.drawable.img_hinge_softclose,
                )
            },
            subtotalToman = sub,
            discountToman = couponDisc,
            shippingToman = ship,
            creditUsedToman = creditUsed,
            totalPaidToman = paid,
            paymentMethodFa = when (checkoutPaymentMethodId) {
                "credit" -> "اعتبار حساب کاربری"
                "invoice_pro" -> "ثبت فاکتور همکار"
                else -> "درگاه اینترنتی شاپرک"
            },
            trackingCode = refCode,
            addressSummaryFa = "${addr.cityFa}، ${addr.fullAddressFa}",
            shippingMethodFa = when (checkoutShippingId) {
                "pickup_warehouse" -> "تحویل حضوری انبار مرکزی"
                "express_tehran" -> "پیک اختصاصی ایرانی یراق"
                else -> "ارسال باربری / تیپاکس"
            },
            timelineSteps = listOf(
                "ثبت و تایید پرداخت" to true,
                "جمع‌آوری و کنترل کیفیت انبار" to false,
                "تحویل به پیک / باربری" to false,
                "تحویل به مشتری" to false,
            ),
        )
        orders = listOf(newOrder) + orders
        if (creditUsed > 0) {
            userProfile = userProfile.copy(
                availableCreditToman = (userProfile.availableCreditToman - creditUsed).coerceAtLeast(0L)
            )
            creditTransactions = listOf(
                CreditTransaction(
                    id = "tx_${System.currentTimeMillis()}",
                    titleFa = "کسر اعتبار بابت سفارش $orderNum",
                    dateFa = "۱۴۰۵/۰۹/۰۷",
                    amountToman = creditUsed,
                    isCreditIncrease = false,
                    referenceFa = "سفارش $orderNum",
                )
            ) + creditTransactions
        }
        invoices = listOf(
            Invoice(
                id = "inv_${System.currentTimeMillis()}",
                invoiceNumber = "F-1405-${(6000..9999).random()}",
                orderNumber = orderNum,
                dateFa = "۱۴۰۵/۰۹/۰۷",
                amountToman = paid + creditUsed,
                isPaid = true,
                isCustomDoor = false,
                taxToman = ((paid + creditUsed) * 9L) / 100L,
                summaryFa = "فاکتور خرید ${cartItems.size.toPersian()} قلم یراق‌آلات",
            )
        ) + invoices

        lastCompletedOrderNumber = orderNum
        lastPaymentRefCode = refCode
        cartItems = emptyList()
        appliedCouponCode = null
        checkoutUseCredit = false
    }

    fun resetPaymentState() {
        paymentFlowState = PaymentFlowState.IDLE
    }

    // Auth Actions
    fun completeOtpLogin(mobile: String, fullName: String, accountType: String) {
        userProfile = userProfile.copy(
            isLoggedIn = true,
            mobile = mobile.toAsciiDigits(),
            fullNameFa = fullName.ifBlank { "کاربر ایرانی یراق" },
            accountTypeFa = accountType,
        )
        authExpiredPrompt = false
        showMessage("خوش آمدید، ${userProfile.fullNameFa}")
    }

    fun logout() {
        userProfile = UserProfile(isLoggedIn = false)
        showMessage("از حساب کاربری خارج شدید")
    }

    fun triggerExpiredSessionDemo() {
        authExpiredPrompt = true
        userProfile = userProfile.copy(isLoggedIn = false)
    }

    fun revokeSession(sessionId: String) {
        sessions = sessions.filterNot { it.id == sessionId }
        showMessage("نشست دستگاه موردنظر لغو شد")
    }

    // Addresses
    fun saveAddress(address: Address) {
        val cleaned = if (address.isDefault) {
            addresses.map { it.copy(isDefault = false) }
        } else addresses
        val exists = cleaned.any { it.id == address.id }
        addresses = if (exists) {
            cleaned.map { if (it.id == address.id) address else it }
        } else {
            listOf(address) + cleaned
        }
        checkoutAddressId = address.id
        showMessage("آدرس «${address.titleFa}» ذخیره شد")
    }

    // Orders & Returns
    fun reorderItems(order: Order) {
        order.items.forEach { line ->
            val p = allProducts.find { it.id == line.productId }
            if (p != null) {
                addToCart(p, p.defaultVariant, line.quantity)
            }
        }
        showMessage("اقلام سفارش ${order.orderNumber} به سبد خرید اضافه شد")
    }

    fun cancelOrder(orderId: String) {
        orders = orders.map {
            if (it.id == orderId && it.status == OrderStatus.PROCESSING) {
                it.copy(status = OrderStatus.CANCELLED)
            } else it
        }
        showMessage("درخواست لغو سفارش ثبت شد")
    }

    fun submitReturnRequest(orderNumber: String, productTitle: String, reason: String, amount: Long) {
        val newReq = ReturnRequest(
            id = "ret_${System.currentTimeMillis()}",
            orderNumber = orderNumber,
            productTitleFa = productTitle,
            reasonFa = reason,
            dateFa = "۱۴۰۵/۰۹/۰۷",
            status = ReturnStatus.REVIEWING,
            refundAmountToman = amount,
        )
        returnRequests = listOf(newReq) + returnRequests
        showMessage("درخواست مرجوعی ثبت و به کارشناس ارجاع شد")
    }

    // Reviews
    fun submitReview(productId: String, rating: Int, comment: String) {
        val newRev = Review(
            id = "rev_${System.currentTimeMillis()}",
            productId = productId,
            authorFa = if (userProfile.isLoggedIn) userProfile.fullNameFa else "کاربر ایرانی یراق",
            roleBadgeFa = if (userProfile.isLoggedIn) userProfile.accountTypeFa else "خریدار",
            dateFa = "۱۴۰۵/۰۹/۰۷",
            rating = rating,
            commentFa = comment,
            isVerifiedBuyer = userProfile.isLoggedIn,
            helpfulCount = 0,
        )
        reviews = listOf(newRev) + reviews
        showMessage("دیدگاه شما ثبت شد")
    }

    // Notifications
    val unreadNotificationCount: Int get() = notifications.count { !it.isRead }

    fun markNotificationRead(id: String) {
        notifications = notifications.map { if (it.id == id) it.copy(isRead = true) else it }
    }

    fun markAllNotificationsRead() {
        notifications = notifications.map { it.copy(isRead = true) }
        showMessage("همه اعلان‌ها خوانده شد")
    }

    init {
        loadCatalog()
    }
}

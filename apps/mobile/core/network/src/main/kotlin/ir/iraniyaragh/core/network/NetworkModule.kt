package ir.iraniyaragh.core.network

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ir.iraniyaragh.core.common.AppDispatchers
import ir.iraniyaragh.core.database.CatalogDao
import ir.iraniyaragh.core.model.AuthRepository
import ir.iraniyaragh.core.model.BlogRepository
import ir.iraniyaragh.core.model.CartRepository
import ir.iraniyaragh.core.model.CartReorderRepository
import ir.iraniyaragh.core.model.CatalogRepository
import ir.iraniyaragh.core.model.CheckoutRepository
import ir.iraniyaragh.core.model.CommerceAlertsRepository
import ir.iraniyaragh.core.model.CreditRepository
import ir.iraniyaragh.core.model.CustomerCartShippingRepository
import ir.iraniyaragh.core.model.CustomerProfileRepository
import ir.iraniyaragh.core.model.CustomerProjectsRepository
import ir.iraniyaragh.core.model.CustomerTradeRepository
import ir.iraniyaragh.core.model.DoorRepository
import ir.iraniyaragh.core.model.IdempotencyStore
import ir.iraniyaragh.core.model.InvoiceRepository
import ir.iraniyaragh.core.model.LoyaltyRepository
import ir.iraniyaragh.core.model.NotificationRepository
import ir.iraniyaragh.core.model.OrderRepository
import ir.iraniyaragh.core.model.PaymentHandoffLauncher
import ir.iraniyaragh.core.model.PaymentRepository
import ir.iraniyaragh.core.model.PublicCommerceEstimateRepository
import ir.iraniyaragh.core.model.PublicShippingCampaignRepository
import ir.iraniyaragh.core.model.ProductComplementsRepository
import ir.iraniyaragh.core.model.PendingOperationReconciler
import ir.iraniyaragh.core.model.ReconciliationScheduler
import ir.iraniyaragh.core.model.ReviewRepository
import ir.iraniyaragh.core.model.SessionEventBus
import ir.iraniyaragh.core.model.SessionManager
import ir.iraniyaragh.core.model.SupportRepository
import ir.iraniyaragh.core.model.TradeQuickOrderRepository
import ir.iraniyaragh.core.model.WishlistRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import okhttp3.CookieJar
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides
    @Singleton
    fun json(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    @Provides
    @Singleton
    fun dispatchers(): AppDispatchers = AppDispatchers(
        main = Dispatchers.Main.immediate,
        io = Dispatchers.IO,
        default = Dispatchers.Default,
    )

    @Provides
    @Singleton
    @Named("public")
    fun publicOkHttp(
        retry: IdempotentRetryInterceptor,
        requestHeaders: RequestHeaderInterceptor,
        etags: CatalogETagInterceptor,
        cookies: GuestCartCookieJar,
        guestProof: GuestCartProofInterceptor,
    ): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .cookieJar(cookies)
        .addInterceptor(retry)
        .addInterceptor(requestHeaders)
        .addInterceptor(guestProof)
        .addInterceptor(etags)
        .build()

    @Provides
    @Singleton
    fun okHttp(
        @Named("public") client: OkHttpClient,
        authorization: AuthorizationInterceptor,
        authenticator: SessionAuthenticator,
    ): OkHttpClient = client.newBuilder()
        .addInterceptor(authorization)
        .authenticator(authenticator)
        .build()

    @Provides
    @Singleton
    @Named("public")
    fun publicRetrofit(
        @Named("public") client: OkHttpClient,
        json: Json,
        baseUrl: String,
    ): Retrofit = newRetrofit(baseUrl, client, json)

    @Provides
    @Singleton
    fun retrofit(client: OkHttpClient, json: Json, baseUrl: String): Retrofit = newRetrofit(baseUrl, client, json)

    private fun newRetrofit(baseUrl: String, client: OkHttpClient, json: Json): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    @Provides
    @Singleton
    @Named("native")
    fun nativeAuthApi(@Named("public") retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)

    @Provides
    @Singleton
    @Named("protected")
    fun protectedAuthApi(retrofit: Retrofit): AuthApi = retrofit.create(AuthApi::class.java)

    @Provides
    @Singleton
    fun catalogApi(retrofit: Retrofit): CatalogApi = retrofit.create(CatalogApi::class.java)

    @Provides
    @Singleton
    fun customerProfileApi(retrofit: Retrofit): CustomerProfileApi = retrofit.create(CustomerProfileApi::class.java)

    @Provides
    @Singleton
    fun wishlistApi(retrofit: Retrofit): WishlistApi = retrofit.create(WishlistApi::class.java)

    @Provides
    @Singleton
    fun authRepository(
        @Named("native") nativeApi: AuthApi,
        @Named("protected") protectedApi: AuthApi,
        json: Json,
    ): AuthRepository = AuthRepositoryImpl(nativeApi, protectedApi, json)

    @Provides
    @Singleton
    fun customerProfileRepository(
        api: CustomerProfileApi,
        json: Json,
    ): CustomerProfileRepository = CustomerProfileRepositoryImpl(api, json)

    @Provides
    @Singleton
    fun wishlistRepository(api: WishlistApi, json: Json, manager: SessionManager): WishlistRepository =
        WishlistRepositoryImpl(api, json, manager)

    @Provides
    @Singleton
    fun tokenRefresher(@Named("native") api: AuthApi, json: Json): TokenRefresher = RetrofitTokenRefresher(api, json)

    @Provides
    @Singleton
    fun refreshCoordinator(impl: SingleFlightRefreshCoordinator): RefreshCoordinator = impl

    @Provides
    @Singleton
    fun sessionEventBus(impl: SessionEventBusImpl): SessionEventBus = impl

    @Provides
    @Singleton
    fun sessionManager(impl: NativeSessionManager): SessionManager = impl

    @Provides
    @Singleton
    fun catalogRepository(
        api: CatalogApi,
        dao: CatalogDao,
        json: Json,
        dispatchers: AppDispatchers,
        @Named("appOrigin") appOrigin: String,
    ): CatalogRepository = CatalogRepositoryImpl(api, dao, json, dispatchers, appOrigin)

    @Provides
    @Singleton
    fun guestCartApi(@Named("public") retrofit: Retrofit): GuestCartApi = retrofit.create(GuestCartApi::class.java)

    @Provides
    @Singleton
    fun cartApi(retrofit: Retrofit): CartApi = retrofit.create(CartApi::class.java)

    @Provides
    @Singleton
    fun customerCartShippingApi(retrofit: Retrofit): CustomerCartShippingApi = retrofit.create(CustomerCartShippingApi::class.java)

    @Provides
    @Singleton
    fun customerCartShippingRepository(impl: CustomerCartShippingRepositoryImpl): CustomerCartShippingRepository = impl

    @Provides
    @Singleton
    fun publicEstimateApi(@Named("public") retrofit: Retrofit): PublicCommerceEstimateApi =
        retrofit.create(PublicCommerceEstimateApi::class.java)

    @Provides
    @Singleton
    fun publicEstimateRepository(impl: PublicCommerceEstimateRepositoryImpl): PublicCommerceEstimateRepository = impl

    @Provides
    @Singleton
    fun publicCampaignApi(@Named("public") retrofit: Retrofit, @Named("public") http: OkHttpClient): PublicCampaignApi =
        retrofit.newBuilder()
            .client(http.newBuilder().cookieJar(CookieJar.NO_COOKIES).build())
            .build()
            .create(PublicCampaignApi::class.java)

    @Provides
    @Singleton
    fun publicShippingCampaignRepository(impl: PublicShippingCampaignRepositoryImpl): PublicShippingCampaignRepository = impl

    @Provides
    @Singleton
    fun productComplementsApi(@Named("public") retrofit: Retrofit): ProductComplementsApi =
        retrofit.create(ProductComplementsApi::class.java)

    @Provides
    @Singleton
    fun productComplementsRepository(impl: ProductComplementsRepositoryImpl): ProductComplementsRepository = impl

    @Provides
    @Singleton
    fun checkoutApi(retrofit: Retrofit): CheckoutApi = retrofit.create(CheckoutApi::class.java)

    @Provides
    @Singleton
    fun orderApi(retrofit: Retrofit): OrderApi = retrofit.create(OrderApi::class.java)

    @Provides
    @Singleton
    fun paymentApi(retrofit: Retrofit): PaymentApi = retrofit.create(PaymentApi::class.java)

    @Provides
    @Singleton
    fun paymentCallbackApi(@Named("public") retrofit: Retrofit): PaymentCallbackApi =
        retrofit.create(PaymentCallbackApi::class.java)

    @Provides
    @Singleton
    fun reconciliationScheduler(impl: WorkManagerReconciliationScheduler): ReconciliationScheduler = impl

    @Provides
    @Singleton
    fun idempotencyRunner(
        store: IdempotencyStore,
        scheduler: ReconciliationScheduler,
    ): IdempotencyRunner = IdempotencyRunner(store, scheduler)

    @Provides
    @Singleton
    fun cartRepository(impl: CartRepositoryImpl): CartRepository = impl

    @Provides
    @Singleton
    fun cartReorderRepository(impl: CartRepositoryImpl): CartReorderRepository = impl

    @Provides
    @Singleton
    fun checkoutRepository(impl: CheckoutRepositoryImpl): CheckoutRepository = impl

    @Provides
    @Singleton
    fun orderRepository(impl: OrderRepositoryImpl): OrderRepository = impl

    @Provides
    @Singleton
    fun paymentRepository(impl: PaymentRepositoryImpl): PaymentRepository = impl

    @Provides
    @Singleton
    fun pendingOperationReconciler(impl: PaymentRepositoryImpl): PendingOperationReconciler = impl

    @Provides
    @Singleton
    fun paymentHandoffLauncher(impl: PaymentHandoffLauncherImpl): PaymentHandoffLauncher = impl

    @Provides
    @Singleton
    fun tradeQuickOrderApi(retrofit: Retrofit): TradeQuickOrderApi =
        retrofit.create(TradeQuickOrderApi::class.java)

    @Provides
    @Singleton
    fun tradeQuickOrderRepository(impl: TradeQuickOrderRepositoryImpl): TradeQuickOrderRepository = impl

    @Provides
    @Singleton
    fun customerTradeApi(retrofit: Retrofit): CustomerTradeApi = retrofit.create(CustomerTradeApi::class.java)

    @Provides
    @Singleton
    fun customerTradeRepository(impl: CustomerTradeRepositoryImpl): CustomerTradeRepository = impl

    @Provides
    @Singleton
    fun customerProjectsApi(retrofit: Retrofit): CustomerProjectsApi = retrofit.create(CustomerProjectsApi::class.java)

    @Provides
    @Singleton
    fun customerProjectsRepository(impl: CustomerProjectsRepositoryImpl): CustomerProjectsRepository = impl

    @Provides
    @Singleton
    fun loyaltyApi(retrofit: Retrofit): LoyaltyApi = retrofit.create(LoyaltyApi::class.java)

    @Provides
    @Singleton
    fun loyaltyRepository(impl: LoyaltyRepositoryImpl): LoyaltyRepository = impl

    @Provides
    @Singleton
    fun commerceAlertsApi(retrofit: Retrofit): CommerceAlertsApi = retrofit.create(CommerceAlertsApi::class.java)

    @Provides
    @Singleton
    fun commerceAlertsRepository(impl: CommerceAlertsRepositoryImpl): CommerceAlertsRepository = impl

    @Provides
    @Singleton
    fun notificationApi(retrofit: Retrofit): NotificationApi = retrofit.create(NotificationApi::class.java)

    @Provides
    @Singleton
    fun creditApi(retrofit: Retrofit): CreditApi = retrofit.create(CreditApi::class.java)

    @Provides
    @Singleton
    fun invoiceApi(retrofit: Retrofit): InvoiceApi = retrofit.create(InvoiceApi::class.java)

    @Provides
    @Singleton
    fun blogApi(retrofit: Retrofit): BlogApi = retrofit.create(BlogApi::class.java)

    @Provides
    @Singleton
    fun reviewApi(retrofit: Retrofit): ReviewApi = retrofit.create(ReviewApi::class.java)

    @Provides
    @Singleton
    fun supportApi(retrofit: Retrofit): SupportApi = retrofit.create(SupportApi::class.java)

    @Provides
    @Singleton
    fun doorApi(retrofit: Retrofit): DoorApi = retrofit.create(DoorApi::class.java)

    @Provides
    @Singleton
    fun notificationRepository(api: NotificationApi, json: Json): NotificationRepository =
        NotificationRepositoryImpl(api, json)

    @Provides
    @Singleton
    fun creditRepository(api: CreditApi, json: Json): CreditRepository = CreditRepositoryImpl(api, json)

    @Provides
    @Singleton
    fun invoiceRepository(api: InvoiceApi, json: Json): InvoiceRepository = InvoiceRepositoryImpl(api, json)

    @Provides
    @Singleton
    fun blogRepository(
        api: BlogApi,
        json: Json,
        @Named("appOrigin") appOrigin: String,
    ): BlogRepository = BlogRepositoryImpl(api, json, appOrigin)

    @Provides
    @Singleton
    fun reviewRepository(api: ReviewApi, json: Json): ReviewRepository = ReviewRepositoryImpl(api, json)

    @Provides
    @Singleton
    fun supportRepository(api: SupportApi, json: Json): SupportRepository = SupportRepositoryImpl(api, json)

    @Provides
    @Singleton
    fun doorRepository(api: DoorApi, json: Json): DoorRepository = DoorRepositoryImpl(api, json)
}

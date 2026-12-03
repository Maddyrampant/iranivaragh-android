package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppDispatchers
import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.common.getOrNull
import ir.iraniyaragh.core.common.map
import ir.iraniyaragh.core.database.CatalogDao
import ir.iraniyaragh.core.database.toDomain
import ir.iraniyaragh.core.database.toEntity
import ir.iraniyaragh.core.model.Brand
import ir.iraniyaragh.core.model.CatalogPage
import ir.iraniyaragh.core.model.CatalogRepository
import ir.iraniyaragh.core.model.Category
import ir.iraniyaragh.core.model.CategoryFilters
import ir.iraniyaragh.core.model.HomeContent
import ir.iraniyaragh.core.model.PageMeta
import ir.iraniyaragh.core.model.ProductDetail
import ir.iraniyaragh.core.model.ProductQuery
import ir.iraniyaragh.core.model.ProductSummary
import ir.iraniyaragh.core.model.ProductVariant
import ir.iraniyaragh.core.model.SearchQuery
import ir.iraniyaragh.core.model.SearchResult
import ir.iraniyaragh.core.model.ShopConfig
import ir.iraniyaragh.core.model.ShopContent
import ir.iraniyaragh.core.model.ShopSection
import ir.iraniyaragh.core.model.ShopSectionContent
import ir.iraniyaragh.core.model.StockStatus
import ir.iraniyaragh.core.model.StorefrontSupport
import ir.iraniyaragh.core.network.dto.ApiEnvelope
import ir.iraniyaragh.core.network.dto.ProductListItemDto
import ir.iraniyaragh.core.network.dto.SearchClickRequestDto
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import retrofit2.Response
import java.math.BigInteger
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class CatalogRepositoryImpl @Inject constructor(
    private val api: CatalogApi,
    private val dao: CatalogDao,
    private val json: Json,
    private val dispatchers: AppDispatchers,
    @Named("appOrigin") private val appOrigin: String,
) : CatalogRepository {

    override suspend fun home(): AppResult<HomeContent> = withContext(dispatchers.io) {
        coroutineScope {
            val heroDeferred = async { unwrap { api.homeHero() } }
            val bannersDeferred = async { unwrap { api.homeBanners() } }
            val categoriesDeferred = async { unwrap { api.categoryTree() } }
            val brandsDeferred = async { unwrap { api.brands() } }
            val featuredDeferred = async {
                unwrap { api.products(mapOf("perPage" to "8", "sortBy" to "popular", "available" to "true")) }
            }
            val newestDeferred = async {
                unwrap { api.products(mapOf("perPage" to "8", "sortBy" to "createdAt", "sortDir" to "desc")) }
            }

            val heroResult = heroDeferred.await()
            val bannersResult = bannersDeferred.await()
            val categoriesResult = categoriesDeferred.await()
            val brandsResult = brandsDeferred.await()
            val featuredResult = featuredDeferred.await()
            val newestResult = newestDeferred.await()
            val results = listOf(heroResult, bannersResult, categoriesResult, brandsResult, featuredResult, newestResult)
            val firstFailure = results.firstFailure()
            val usingCachedFeatured = featuredResult is AppResult.Failure
            val cached = if (usingCachedFeatured) cachedProducts(8) else emptyList()
            val featuredProducts = when (featuredResult) {
                is AppResult.Success -> featuredResult.data.items.map { it.toDomain().withOrigin(appOrigin) }
                is AppResult.Failure -> cached
            }
            if (results.all { it is AppResult.Failure } && featuredProducts.isEmpty()) {
                return@coroutineScope AppResult.Failure(firstFailure ?: AppError(AppErrorKind.UNKNOWN))
            }
            if (featuredResult is AppResult.Success) cache(featuredResult.data.items)

            AppResult.Success(
                HomeContent(
                    hero = (heroResult as? AppResult.Success)?.data?.banners.orEmpty().map { it.toDomain().withOrigin(appOrigin) },
                    banners = (bannersResult as? AppResult.Success)?.data?.banners.orEmpty()
                        .map { it.toDomain().withOrigin(appOrigin) },
                    categories = (categoriesResult as? AppResult.Success)?.data?.tree.orEmpty()
                        .map { it.toDomain().withOrigin(appOrigin) },
                    brands = (brandsResult as? AppResult.Success)?.data?.items.orEmpty()
                        .map { it.toDomain().withOrigin(appOrigin) },
                    featuredProducts = featuredProducts,
                    newArrivals = (newestResult as? AppResult.Success)?.data?.items.orEmpty()
                        .map { it.toDomain().withOrigin(appOrigin) },
                ),
                etag = (featuredResult as? AppResult.Success)?.etag,
                notModified = usingCachedFeatured && featuredProducts.isNotEmpty(),
                partialFailure = firstFailure,
            )
        }
    }

    override suspend fun shop(): AppResult<ShopContent> = withContext(dispatchers.io) {
        coroutineScope {
            val configDeferred = async { unwrap { api.shopConfig() } }
            val treeDeferred = async { unwrap { api.categoryTree() } }
            val brandsDeferred = async { unwrap { api.brands() } }

            val configResult = configDeferred.await()
            val treeResult = treeDeferred.await()
            val brandsResult = brandsDeferred.await()
            val results = listOf(configResult, treeResult, brandsResult)
            val firstFailure = results.firstFailure()
            val usingCachedSections = configResult is AppResult.Failure
            val cached = if (usingCachedSections) cachedProducts(8) else emptyList()
            val offline = offlineShop(cached)
            if (results.all { it is AppResult.Failure } && cached.isEmpty()) {
                return@coroutineScope AppResult.Failure(firstFailure ?: AppError(AppErrorKind.UNKNOWN))
            }
            if (results.all { it is AppResult.Failure }) {
                return@coroutineScope AppResult.Success(
                    offline,
                    notModified = true,
                    partialFailure = firstFailure,
                )
            }

            val config = when (configResult) {
                is AppResult.Success -> configResult.data.config.toDomain().withOrigin(appOrigin)
                is AppResult.Failure -> offline.config
            }
            val allCategories = (treeResult as? AppResult.Success)?.data?.tree.orEmpty()
                .map { it.toDomain().withOrigin(appOrigin) }
                .let(::flatten)
            val allBrands = (brandsResult as? AppResult.Success)?.data?.items.orEmpty()
                .map { it.toDomain().withOrigin(appOrigin) }
            val categoryIds = config.categoryIds.toSet()
            val brandIds = config.brandIds.toSet()
            val categories = if (categoryIds.isEmpty()) allCategories else allCategories.filter { it.id in categoryIds }
            val brands = if (brandIds.isEmpty()) allBrands else allBrands.filter { it.id in brandIds }
            val sections = when (configResult) {
                is AppResult.Success -> config.sections.filter { it.enabled }.map { section ->
                    ShopSectionContent(section, sectionProducts(section))
                }
                is AppResult.Failure -> offline.sections
            }

            AppResult.Success(
                ShopContent(config.copy(sections = sections.map { it.section }), categories, brands, sections),
                etag = (configResult as? AppResult.Success)?.etag,
                notModified = usingCachedSections && cached.isNotEmpty(),
                partialFailure = firstFailure,
            )
        }
    }

    override suspend fun categories(): AppResult<List<Category>> = withContext(dispatchers.io) {
        unwrap { api.categoryTree() }.map { data ->
            data.tree.map { it.toDomain().withOrigin(appOrigin) }
        }
    }

    override suspend fun brands(): AppResult<List<Brand>> = withContext(dispatchers.io) {
        unwrap { api.brands() }.map { data ->
            data.items.map { it.toDomain().withOrigin(appOrigin) }
        }
    }

    override suspend fun products(query: ProductQuery): AppResult<CatalogPage> = withContext(dispatchers.io) {
        val validationError = validateProductQuery(query)
        if (validationError != null) return@withContext AppResult.Failure(validationError)

        val params = buildMap {
            put("page", query.page.toString())
            put("perPage", query.perPage.toString())
            putCommonFilters(
                query.search,
                query.categoryId,
                query.brandId,
                query.sortBy,
                query.sortDir,
                query.minPrice,
                query.maxPrice,
                query.available,
                query.discounted,
                query.ids,
                query.slugs,
                query.attributes,
            )
        }
        when (val result = unwrap { api.products(params) }) {
            is AppResult.Success -> {
                val data = result.data
                cache(data.items)
                AppResult.Success(
                    CatalogPage(data.items.map { it.toDomain().withOrigin(appOrigin) }, data.meta.toDomain()),
                    etag = result.etag,
                )
            }
            is AppResult.Failure -> {
                val cached = cachedFor(query, query.perPage)
                if (cached.isNotEmpty() && isRevalidatable(result.error)) {
                    AppResult.Success(
                        CatalogPage(cached, PageMeta(query.page, cached.size, cached.size, 1)),
                        notModified = true,
                    )
                } else result
            }
        }
    }

    override suspend fun product(idOrSlug: String): AppResult<ProductDetail> = withContext(dispatchers.io) {
        if (idOrSlug.isBlank()) {
            return@withContext AppResult.Failure(validationError())
        }
        when (val result = unwrap { api.product(idOrSlug) }) {
            is AppResult.Success -> {
                val detail = result.data.product.toDomain().withOrigin(appOrigin)
                val enriched = enrichAvailability(detail)
                AppResult.Success(
                    enriched.first,
                    etag = result.etag,
                    partialFailure = enriched.second,
                )
            }
            is AppResult.Failure -> {
                val cached = dao.cachedProduct(idOrSlug)?.toDomain()?.withOrigin(appOrigin)
                if (cached != null && isRevalidatable(result.error)) {
                    AppResult.Success(
                        ProductDetail(
                            product = cached,
                            description = null,
                            brandName = null,
                            categoryName = null,
                            variants = emptyList(),
                            media = listOfNotNull(cached.image),
                        ),
                        notModified = true,
                    )
                } else result
            }
        }
    }

    private suspend fun enrichAvailability(detail: ProductDetail): Pair<ProductDetail, AppError?> {
        val activeIds = detail.variants
            .filter { it.isActive }
            .map { it.id }
            .distinct()
            .take(MAX_AVAILABILITY_VARIANTS)
        val availability = if (activeIds.isEmpty()) {
            AppResult.Success(emptyMap<String, StockStatus>())
        } else {
            executeBody(json, { api.availability(activeIds.joinToString(",")) }) { data ->
                data.items.mapNotNull { item ->
                    item.variantId.takeIf { it.isNotBlank() }?.let { it to item.status.toStockStatus() }
                }.toMap()
            }
        }
        return when (availability) {
            is AppResult.Success -> {
                val variants = detail.variants.map { variant ->
                    if (variant.isActive) {
                        variant.copy(stockStatus = availability.data[variant.id] ?: StockStatus.UNKNOWN)
                    } else {
                        variant
                    }
                }
                val aggregate = aggregateStockStatus(variants.filter { it.isActive }.map(ProductVariant::stockStatus))
                detail.copy(product = detail.product.copy(stockStatus = aggregate), variants = variants) to null
            }
            is AppResult.Failure -> {
                val variants = detail.variants.map { variant ->
                    if (variant.isActive) variant.copy(stockStatus = StockStatus.UNKNOWN) else variant
                }
                detail.copy(product = detail.product.copy(stockStatus = StockStatus.UNKNOWN), variants = variants) to
                    availability.error
            }
        }
    }

    private fun aggregateStockStatus(statuses: List<StockStatus>): StockStatus = when {
        statuses.any { it == StockStatus.IN_STOCK } -> StockStatus.IN_STOCK
        statuses.any { it == StockStatus.LOW_STOCK } -> StockStatus.LOW_STOCK
        statuses.isNotEmpty() && statuses.all { it == StockStatus.OUT_OF_STOCK } -> StockStatus.OUT_OF_STOCK
        else -> StockStatus.UNKNOWN
    }

    override suspend fun categoryFilters(categoryId: String): AppResult<CategoryFilters> = withContext(dispatchers.io) {
        if (categoryId.isBlank()) return@withContext AppResult.Failure(validationError())
        when (val result = unwrap { api.categoryFilters(categoryId) }) {
            is AppResult.Success -> AppResult.Success(result.data.toDomain(), etag = result.etag)
            is AppResult.Failure -> result
        }
    }

    override suspend fun search(query: SearchQuery): AppResult<SearchResult> = withContext(dispatchers.io) {
        val validationError = validateSearchQuery(query)
        if (validationError != null) return@withContext AppResult.Failure(validationError)
        searchCall(query)
    }

    override suspend fun suggest(query: SearchQuery): AppResult<SearchResult> = withContext(dispatchers.io) {
        val validationError = validateSearchQuery(query.copy(page = 1, perPage = 8))
        if (validationError != null) return@withContext AppResult.Failure(validationError)
        searchCall(query.copy(page = 1, perPage = 8, sortBy = "relevance"))
    }

    override suspend fun popularSearches(): AppResult<List<String>> = withContext(dispatchers.io) {
        when (val result = unwrap { api.popular() }) {
            is AppResult.Success -> AppResult.Success(result.data.queries)
            is AppResult.Failure -> result
        }
    }

    override suspend fun recordSearchClick(q: String, productId: String): AppResult<Boolean> = withContext(dispatchers.io) {
        if (q.length !in 2..150 || productId.isBlank()) {
            return@withContext AppResult.Failure(validationError())
        }
        when (val result = unwrap { api.recordClick(SearchClickRequestDto(q, productId)) }) {
            is AppResult.Success -> AppResult.Success(result.data.recorded)
            is AppResult.Failure -> result
        }
    }

    override suspend fun storefrontSupport(): AppResult<StorefrontSupport> = withContext(dispatchers.io) {
        val helper = unwrap { api.storefrontHelper() }
        val contacts = unwrap { api.storefrontContacts() }
        val failure = listOf(helper, contacts).filterIsInstance<AppResult.Failure>().firstOrNull()
        if (failure != null) return@withContext failure
        AppResult.Success(
            StorefrontSupport(
                helperEnabled = (helper as AppResult.Success).data.enabled,
                contacts = (contacts as AppResult.Success).data.links.map { it.toDomain() },
            ),
            etag = (helper as AppResult.Success).etag,
        )
    }

    private suspend fun searchCall(query: SearchQuery): AppResult<SearchResult> {
        val params = buildMap {
            put("q", query.q)
            put("page", query.page.toString())
            put("perPage", query.perPage.toString())
            put("sortBy", query.sortBy)
            putCommonFilters(
                null,
                query.categoryId,
                query.brandId,
                null,
                query.sortDir,
                query.minPrice,
                query.maxPrice,
                query.available,
                query.discounted,
                query.ids,
                query.slugs,
                query.attributes,
            )
        }
        return when (val result = unwrap { api.search(params) }) {
            is AppResult.Success -> {
                val data = result.data
                cache(data.items)
                AppResult.Success(
                    SearchResult(
                        page = CatalogPage(data.items.map { it.toDomain().withOrigin(appOrigin) }, data.meta.toDomain()),
                        facets = data.facets.categories.map { it.toDomain() } + data.facets.brands.map { it.toDomain() },
                        facetGroups = mapOf(
                            "categories" to data.facets.categories.map { it.toDomain() },
                            "brands" to data.facets.brands.map { it.toDomain() },
                        ),
                        correctedQuery = data.correctedQuery,
                        degraded = data.degraded,
                    ),
                )
            }
            is AppResult.Failure -> {
                val cached = cachedFor(query.toProductQuery(), query.perPage)
                if (cached.isNotEmpty() && isRevalidatable(result.error)) {
                    AppResult.Success(
                        SearchResult(
                            page = CatalogPage(cached, PageMeta(query.page, cached.size, cached.size, 1)),
                            facets = emptyList(),
                            facetGroups = emptyMap(),
                            correctedQuery = null,
                            degraded = true,
                        ),
                        notModified = true,
                    )
                } else result
            }
        }
    }

    private suspend fun sectionProducts(section: ShopSection): List<ProductSummary> {
        val limit = section.limit.coerceIn(1, 24)
        if (section.kind == "recent") return cachedProducts(limit)
        if (section.kind == "categories" || section.kind == "brands") return emptyList()
        val query = when (section.kind) {
            "offers" -> ProductQuery(
                perPage = limit,
                discounted = true,
                sortBy = "price",
                sortDir = "asc",
                categoryId = section.categoryId,
            )
            "newest" -> ProductQuery(
                perPage = limit,
                sortBy = "createdAt",
                sortDir = "desc",
                categoryId = section.categoryId,
            )
            "bestsellers" -> ProductQuery(
                perPage = limit,
                sortBy = "popular",
                sortDir = "desc",
                categoryId = section.categoryId,
            )
            else -> ProductQuery(
                perPage = limit,
                categoryId = section.categoryId,
                ids = section.productIds.takeIf { it.isNotEmpty() },
            )
        }
        return products(query).getOrNull()?.items.orEmpty()
    }

    private fun offlineShop(cached: List<ProductSummary>): ShopContent {
        val section = ShopSection("recent", "recent", "", "", true, cached.size, null, emptyList())
        val config = ShopConfig(emptyList(), emptyList(), emptyList(), emptyList(), listOf(section))
        return ShopContent(config, emptyList(), emptyList(), listOf(ShopSectionContent(section, cached)))
    }

    private fun flatten(categories: List<ir.iraniyaragh.core.model.Category>): List<ir.iraniyaragh.core.model.Category> =
        categories + categories.flatMap { flatten(it.children) }

    private suspend fun <T> unwrap(call: suspend () -> Response<ApiEnvelope<T>>): AppResult<T> {
        val response = try {
            call()
        } catch (throwable: Throwable) {
            return AppResult.Failure(ApiErrors.from(throwable))
        }
        if (response.code() == 304) {
            return AppResult.Failure(AppError(AppErrorKind.API, code = "NOT_MODIFIED", statusCode = 304))
        }
        if (!response.isSuccessful) return AppResult.Failure(ApiErrors.from(response, json))
        val body = response.body()
            ?: return AppResult.Failure(AppError(AppErrorKind.UNKNOWN, message = "Empty response body"))
        return AppResult.Success(body.data, etag = response.headers()["ETag"])
    }

    private fun MutableMap<String, String>.putCommonFilters(
        search: String?,
        categoryId: String?,
        brandId: String?,
        sortBy: String?,
        sortDir: String?,
        minPrice: String?,
        maxPrice: String?,
        available: Boolean?,
        discounted: Boolean?,
        ids: List<String>?,
        slugs: List<String>?,
        attributes: Map<String, String>,
    ) {
        search?.takeIf { it.isNotBlank() }?.let { put("search", it) }
        categoryId?.let { put("categoryId", it) }
        brandId?.let { put("brandId", it) }
        sortBy?.let { put("sortBy", it) }
        sortDir?.let { put("sortDir", it) }
        minPrice?.let { put("minPrice", it) }
        maxPrice?.let { put("maxPrice", it) }
        available?.let { put("available", it.toString()) }
        discounted?.let { put("discounted", it.toString()) }
        ids?.takeIf { it.isNotEmpty() }?.let { put("ids", it.joinToString(",")) }
        slugs?.takeIf { it.isNotEmpty() }?.let { put("slugs", it.joinToString(",")) }
        if (attributes.isNotEmpty()) {
            put("attributes", buildJsonObject { attributes.forEach { (code, value) -> put(code, value) } }.toString())
        }
    }

    private fun validateProductQuery(query: ProductQuery): AppError? {
        if (query.page < 1 || query.perPage !in 1..100) return validationError()
        query.sortBy?.let { if (it !in CATALOG_SORTS) return validationError() }
        query.sortDir?.let { if (it !in setOf("asc", "desc")) return validationError() }
        if (query.ids?.size?.let { it > 24 || it == 0 } == true) return validationError()
        if (query.slugs?.size?.let { it > 40 || it == 0 } == true) return validationError()
        if (query.attributes.size > 8) return validationError()
        if (query.attributes.any { (code, value) -> !ATTRIBUTE_CODE.matches(code) || !ATTRIBUTE_CODE.matches(value) }) {
            return validationError()
        }
        return validatePrices(query.minPrice, query.maxPrice)
    }

    private fun validateSearchQuery(query: SearchQuery): AppError? {
        if (query.q.length !in 2..150) return validationError()
        if (query.page < 1 || query.perPage !in 1..24) return validationError()
        if (query.sortBy !in SEARCH_SORTS) return validationError()
        query.sortDir?.let { if (it !in setOf("asc", "desc")) return validationError() }
        if (query.ids?.size?.let { it > 24 || it == 0 } == true) return validationError()
        if (query.slugs?.size?.let { it > 40 || it == 0 } == true) return validationError()
        if (query.attributes.size > 8) return validationError()
        if (query.attributes.any { (code, value) -> !ATTRIBUTE_CODE.matches(code) || !ATTRIBUTE_CODE.matches(value) }) {
            return validationError()
        }
        return validatePrices(query.minPrice, query.maxPrice)
    }

    private fun validatePrices(minPrice: String?, maxPrice: String?): AppError? {
        val min = minPrice?.toBigIntegerOrNull()
        val max = maxPrice?.toBigIntegerOrNull()
        if ((minPrice != null && (min == null || minPrice.length !in 1..15)) ||
            (maxPrice != null && (max == null || maxPrice.length !in 1..15))
        ) return validationError()
        if (min != null && max != null && min > max) return validationError()
        return null
    }

    private fun validationError() = AppError(AppErrorKind.VALIDATION, code = "VALIDATION_ERROR")

    private fun isRevalidatable(error: AppError) =
        error.kind == AppErrorKind.OFFLINE || error.kind == AppErrorKind.TIMEOUT || error.code == "NOT_MODIFIED"

    private suspend fun cachedProducts(limit: Int) = dao.cachedProducts(limit).map { it.toDomain().withOrigin(appOrigin) }

    private suspend fun cachedFor(query: ProductQuery, limit: Int): List<ProductSummary> {
        if (query.attributes.isNotEmpty()) return emptyList()
        val search = query.search?.trim()?.lowercase()
        val min = query.minPrice?.toBigIntegerOrNull()
        val max = query.maxPrice?.toBigIntegerOrNull()
        return dao.cachedProducts(MAX_CACHE_SCAN).map { it.toDomain().withOrigin(appOrigin) }
            .filter { product ->
                val matchesSearch = search.isNullOrEmpty() ||
                    product.name.contains(search, ignoreCase = true) || product.slug.contains(search, ignoreCase = true)
                val matchesIds = query.ids?.let { product.id in it } ?: true
                val matchesSlugs = query.slugs?.let { product.slug in it } ?: true
                val price = product.startingPrice?.amount ?: BigInteger.ZERO
                matchesSearch && matchesIds && matchesSlugs &&
                    (query.brandId == null || product.brandId == query.brandId) &&
                    (query.categoryId == null || product.categoryId == query.categoryId) &&
                    (min == null || price >= min) && (max == null || price <= max) &&
                    (query.available != true || product.stockStatus != ir.iraniyaragh.core.model.StockStatus.OUT_OF_STOCK) &&
                    (query.discounted != true || (product.previousPrice != null && product.previousPrice!!.amount > price))
            }
            .take(limit)
    }

    private suspend fun cache(items: List<ProductListItemDto>) {
        val now = System.currentTimeMillis()
        dao.upsert(items.map { it.toDomain().withOrigin(appOrigin).toEntity(now) })
        dao.evictBefore(now - CACHE_TTL_MS)
    }

    private fun List<AppResult<*>>.firstFailure(): AppError? =
        filterIsInstance<AppResult.Failure>().firstOrNull()?.error

    private fun SearchQuery.toProductQuery() = ProductQuery(
        page = page,
        perPage = perPage,
        search = q,
        categoryId = categoryId,
        brandId = brandId,
        sortBy = sortBy,
        sortDir = sortDir,
        minPrice = minPrice,
        maxPrice = maxPrice,
        available = available,
        discounted = discounted,
        ids = ids,
        slugs = slugs,
        attributes = attributes,
    )

    private companion object {
        const val CACHE_TTL_MS = 7L * 24 * 60 * 60 * 1000
        const val MAX_CACHE_SCAN = 500
        const val MAX_AVAILABILITY_VARIANTS = 100
        val ATTRIBUTE_CODE = Regex("^[a-z0-9-]{1,40}$")
        val CATALOG_SORTS = setOf("name", "createdAt", "updatedAt", "popular", "price")
        val SEARCH_SORTS = setOf("relevance", "createdAt", "popular", "price")
    }
}

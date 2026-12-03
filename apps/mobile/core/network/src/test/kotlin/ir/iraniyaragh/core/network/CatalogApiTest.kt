package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.network.dto.SearchClickRequestDto
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.SocketEffect
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class CatalogApiTest {
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }

    @Test
    fun parsesEnvelopeAndSendsConditionalETag() = runTest {
        val server = MockWebServer()
        server.start()
        val client = OkHttpClient.Builder().addInterceptor(CatalogETagInterceptor()).build()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(CatalogApi::class.java)

        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .addHeader("ETag", "\"catalog-v1\"")
                .addHeader("Cache-Control", "public, no-cache")
                .body(
                    """{"data":{"items":[{"id":"p1","name":"یراق","slug":"yragh","startingPrice":{"amount":"12000","currency":"IRR"},"stockStatus":"IN_STOCK"}],"meta":{"page":1,"perPage":24,"total":1,"pages":1}}}""",
                )
                .build(),
        )
        val first = api.products(mapOf("page" to "1"))
        assertEquals(200, first.code())
        assertEquals("یراق", first.body()?.data?.items?.first()?.name)
        assertNull(server.takeRequest().headers["If-None-Match"])

        server.enqueue(MockResponse.Builder().code(304).build())
        val second = api.products(mapOf("page" to "1"))
        assertEquals(304, second.code())
        assertEquals("\"catalog-v1\"", server.takeRequest().headers["If-None-Match"])
        server.close()
    }

    @Test
    fun mapsStableErrorEnvelopeAndRequestId() = runTest {
        val server = MockWebServer()
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(CatalogApi::class.java)

        server.enqueue(
            MockResponse.Builder()
                .code(429)
                .body("""{"code":"RATE_LIMITED","message":"too many","requestId":"req-1","statusCode":429}""")
                .build(),
        )
        val response = api.popular()
        val error = ApiErrors.from(response, json)
        assertEquals(AppErrorKind.RATE_LIMITED, error.kind)
        assertEquals("RATE_LIMITED", error.code)
        assertEquals("req-1", error.requestId)
        server.close()
    }

    @Test
    fun routesPhase2PublicCatalogEndpoints() = runTest {
        val server = MockWebServer()
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(CatalogApi::class.java)

        server.enqueue(MockResponse.Builder().code(200).body("""{"data":{"attributes":[]}}""").build())
        server.enqueue(MockResponse.Builder().code(200).body("""{"data":{"config":{}}}""").build())
        server.enqueue(MockResponse.Builder().code(200).body("""{"data":{"enabled":true}}""").build())
        server.enqueue(MockResponse.Builder().code(200).body("""{"data":{"links":[]}}""").build())

        assertEquals(true, api.categoryFilters("c1").isSuccessful)
        assertEquals("/catalog/categories/c1/filters", server.takeRequest().target)
        assertEquals(true, api.shopConfig().isSuccessful)
        assertEquals("/catalog/shop", server.takeRequest().target)
        assertEquals(true, api.storefrontHelper().isSuccessful)
        assertEquals("/catalog/storefront-helper", server.takeRequest().target)
        assertEquals(true, api.storefrontContacts().isSuccessful)
        assertEquals("/catalog/storefront-contacts", server.takeRequest().target)
        server.close()
    }

    @Test
    fun routesPublicAvailabilityFlatResponse() = runTest {
        val server = MockWebServer()
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(CatalogApi::class.java)

        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("""{"items":[{"variantId":"v1","status":"LOW_STOCK"}]}""")
                .build(),
        )

        val response = api.availability("v1,v2")

        assertEquals(200, response.code())
        assertEquals("LOW_STOCK", response.body()?.items?.single()?.status)
        val request = server.takeRequest()
        assertTrue(request.target.startsWith("/inventory/public/availability?"))
        assertTrue(request.target.contains("variantIds="))
        server.close()
    }

    @Test
    fun routesSearchEndpointsAndClickBody() = runTest {
        val server = MockWebServer()
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(CatalogApi::class.java)
        val searchBody = """{"data":{"items":[],"meta":{"page":1,"perPage":24,"total":0,"pages":0}}}"""

        server.enqueue(MockResponse.Builder().code(200).body(searchBody).build())
        server.enqueue(MockResponse.Builder().code(200).body(searchBody).build())
        server.enqueue(MockResponse.Builder().code(200).body("""{"data":{"recorded":true}}""").build())

        val response = api.search(
            mapOf(
                "q" to "یراق",
                "page" to "1",
                "perPage" to "24",
                "sortBy" to "relevance",
                "categoryId" to "c1",
            ),
        )
        assertEquals(true, response.isSuccessful)
        val searchRequest = server.takeRequest()
        assertTrue(searchRequest.target.startsWith("/search/products?"))
        assertTrue(searchRequest.target.contains("q="))
        assertTrue(searchRequest.target.contains("sortBy=relevance"))
        assertTrue(searchRequest.target.contains("categoryId=c1"))

        assertEquals(true, api.suggest(mapOf("q" to "یراق", "perPage" to "8")).isSuccessful)
        val suggestRequest = server.takeRequest()
        assertTrue(suggestRequest.target.startsWith("/search/suggest?"))
        assertTrue(suggestRequest.target.contains("perPage=8"))

        assertEquals(true, api.recordClick(SearchClickRequestDto("یراق", "p1")).isSuccessful)
        val clickRequest = server.takeRequest()
        assertEquals("/search/click", clickRequest.target)
        val clickBody = clickRequest.body?.utf8().orEmpty()
        assertTrue(clickBody.contains("\"productId\":\"p1\""))
        assertTrue(clickBody.contains("\"q\":\"یراق\""))
        server.close()
    }

    @Test
    fun retriesTransientServerErrorsForIdempotentGet() {
        val server = MockWebServer()
        server.start()
        val client = OkHttpClient.Builder()
            .retryOnConnectionFailure(false)
            .addInterceptor(IdempotentRetryInterceptor())
            .build()
        server.enqueue(MockResponse.Builder().code(503).body("busy").build())
        server.enqueue(MockResponse.Builder().code(200).body("ok").build())

        client.newCall(Request.Builder().url(server.url("/catalog/shop")).get().build())
            .execute()
            .use { assertEquals(200, it.code) }
        assertEquals(2, server.requestCount)
        server.close()
    }

    @Test
    fun retriesDisconnectsForIdempotentGet() {
        val server = MockWebServer()
        server.start()
        val client = OkHttpClient.Builder()
            .retryOnConnectionFailure(false)
            .addInterceptor(IdempotentRetryInterceptor())
            .build()
        server.enqueue(MockResponse.Builder().onRequestStart(SocketEffect.CloseSocket()).build())
        server.enqueue(MockResponse.Builder().code(200).body("ok").build())

        client.newCall(Request.Builder().url(server.url("/catalog/categories/tree")).get().build())
            .execute()
            .use { assertEquals(200, it.code) }
        assertEquals(2, server.requestCount)
        server.close()
    }

    @Test
    fun doesNotRetryClientErrorsOrUnsafeMethods() {
        val server = MockWebServer()
        server.start()
        val client = OkHttpClient.Builder()
            .retryOnConnectionFailure(false)
            .addInterceptor(IdempotentRetryInterceptor())
            .build()
        server.enqueue(MockResponse.Builder().code(404).body("missing").build())

        client.newCall(Request.Builder().url(server.url("/catalog/shop")).get().build())
            .execute()
            .use { assertEquals(404, it.code) }
        assertEquals(1, server.requestCount)

        server.enqueue(MockResponse.Builder().code(503).body("busy").build())
        server.enqueue(MockResponse.Builder().code(200).body("ok").build())
        val post = Request.Builder()
            .url(server.url("/search/click"))
            .post("{}".toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(post).execute().use { assertEquals(503, it.code) }
        assertEquals(2, server.requestCount)
        server.close()
    }
}

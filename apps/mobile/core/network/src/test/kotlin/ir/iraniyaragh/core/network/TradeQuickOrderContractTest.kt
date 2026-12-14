package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.model.TradeQuickLine
import ir.iraniyaragh.core.model.TradeQuickStatus
import ir.iraniyaragh.core.network.dto.MoneyDto
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class TradeQuickOrderContractTest {
    private val request = listOf(TradeQuickLine("SKU 2", 5))
    private val key = "a".repeat(64)
    private val price = MoneyDto("100000")
    private val line = TradeQuickPricedLineDto("sku 2", 5, "READY", 8, price, price)
    private val payload = TradeQuickPreviewDto(listOf(line), key, price, price)

    @Test fun normalizesSkusExactlyBeforeMatchingTheEchoAndRejectsDuplicateLines() {
        assertEquals(request, normalizeTradeQuickLines(listOf(TradeQuickLine(" sku\u00a0 2 ", 5))))
        assertNull(normalizeTradeQuickLines(request + TradeQuickLine("sku  2", 1)))
        assertNull(normalizeTradeQuickLines(listOf(TradeQuickLine("sku\t2", 5))))
        assertNull(normalizeTradeQuickLines(listOf(TradeQuickLine("sku 2", 0))))
        assertEquals("é", canonicalSku("e\u0301"))
    }

    @Test fun onlyAnExactReadyPreviewCanAuthorizeACommit() {
        val mapped = requireNotNull(payload.toDomainOrNull(request))
        assertTrue(mapped.canAdd)
        assertEquals(key, mapped.previewKey)
        assertNull(payload.toDomainOrNull(listOf(TradeQuickLine("SKU 2", 6))))
        assertNull(payload.copy(previewKey = "wrong").toDomainOrNull(request))
        assertNull(payload.copy(lines = listOf(line.copy(available = 4))).toDomainOrNull(request))
        assertNull(payload.copy(cartPayable = MoneyDto("100001")).toDomainOrNull(request))
    }

    @Test fun partialStockCannotCreateACommitTokenOrInventATotal() {
        val blocked = line.copy(status = "INSUFFICIENT_STOCK", available = 2, projectedLineTotal = null)
        val mapped = requireNotNull(TradeQuickPreviewDto(listOf(blocked), null, null, null).toDomainOrNull(request))
        assertEquals(TradeQuickStatus.INSUFFICIENT_STOCK, mapped.lines.single().status)
        assertFalse(mapped.canAdd)
        assertNull(mapped.cartPayable)
        assertNull(payload.copy(lines = listOf(blocked)).toDomainOrNull(request))
    }

    @Test fun previewAndCommitUseExactDifferentRoutesAndCommitCarriesCurrentKey() = runTest {
        val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
        MockWebServer().use { server ->
            server.start()
            val api = Retrofit.Builder().baseUrl(server.url("/api/v1/"))
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build().create(TradeQuickOrderApi::class.java)
            repeat(2) { server.enqueue(MockResponse.Builder().code(409).build()) }
            assertEquals(409, api.preview(TradeQuickInputDto(listOf(TradeQuickLineDto("SKU 2", 5)))).code())
            val before = server.takeRequest()
            assertEquals("/api/v1/cart/trade-quick-order/preview", before.target)
            assertNull(before.headers["Idempotency-Key"])
            assertEquals(409, api.add("commit-key", TradeQuickCommitDto(listOf(TradeQuickLineDto("SKU 2", 5)), key)).code())
            val commit = server.takeRequest()
            assertEquals("/api/v1/cart/trade-quick-order", commit.target)
            assertEquals("POST", commit.method)
            assertEquals("commit-key", commit.headers["Idempotency-Key"])
            assertEquals(json.parseToJsonElement("""{"lines":[{"sku":"SKU 2","quantity":5}],"previewKey":"$key"}"""),
                json.parseToJsonElement(commit.body?.utf8().orEmpty()))
        }
    }
}

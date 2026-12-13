package ir.iraniyaragh.core.network

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class CustomerProjectsContractTest {
    private val savedItem = CustomerProjectItemDto("variant-2", 4, "SKU-2", "ریل نمونه", "slide")
    private val savedProject = CustomerProjectDto("project-20", "آشپزخانه", 7, "2026-12-14T00:00:00Z", listOf(savedItem))

    @Test fun preservesRealProjectVersionAndExactVariantQuantity() {
        val project = CustomerProjectsDto(listOf(savedProject)).toDomainOrNull()?.single()
        assertEquals(7, project?.version)
        assertEquals("variant-2", project?.items?.single()?.variantId)
        assertEquals(4, project?.items?.single()?.quantity)
        assertEquals("slide", project?.items?.single()?.productSlug)
        assertNull(savedProject.copy(items = listOf(savedItem.copy(productSlug = null))).toDomainOrNull()?.items?.single()?.productSlug)
    }

    @Test fun rejectsDuplicateInvalidAndOversizedProjectsWithoutInventingData() {
        assertNull(CustomerProjectsDto(listOf(savedProject, savedProject)).toDomainOrNull())
        assertNull(savedProject.copy(version = 0).toDomainOrNull())
        assertNull(savedProject.copy(items = listOf(savedItem, savedItem)).toDomainOrNull())
        assertNull(savedProject.copy(items = listOf(savedItem.copy(quantity = 0))).toDomainOrNull())
        assertNull(checkedProjectTitle(" "))
        assertNull(checkedProjectTitle("x".repeat(101)))
        assertNull(checkedProjectTitle("خراب\tعنوان"))
        assertEquals("آشپزخانه", checkedProjectTitle("  آشپزخانه  "))
    }

    @Test fun saveAndAddUseVersionedPayloadsAndDistinctApiRoutes() = runTest {
        val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
        MockWebServer().use { server ->
            server.start()
            val api = Retrofit.Builder().baseUrl(server.url("/api/v1/"))
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build().create(CustomerProjectsApi::class.java)
            server.enqueue(MockResponse.Builder().code(201).body(
                """{"data":{"project":{"id":"project-20","title":"آشپزخانه","version":1,"updatedAt":"2026-12-14T00:00:00Z","items":[{"variantId":"variant-2","quantity":4,"sku":"SKU-2","title":"ریل نمونه","productSlug":"slide"}]}}}""",
            ).build())
            assertEquals(1, api.save("save-key-01", SaveCustomerProjectDto("آشپزخانه", 24)).body()?.data?.project?.version)
            val save = server.takeRequest()
            assertEquals("/api/v1/customers/me/projects", save.target)
            assertEquals("save-key-01", save.headers["Idempotency-Key"])
            assertEquals(json.parseToJsonElement("""{"title":"آشپزخانه","cartVersion":24}"""), json.parseToJsonElement(save.body?.utf8().orEmpty()))

            server.enqueue(MockResponse.Builder().code(409).build())
            assertEquals(409, api.addToCart("project-20", "cart-key-02", ProjectVersionDto(7)).code())
            val add = server.takeRequest()
            assertEquals("/api/v1/customers/me/projects/project-20/cart", add.target)
            assertEquals("cart-key-02", add.headers["Idempotency-Key"])
            assertEquals(json.parseToJsonElement("""{"expectedVersion":7}"""), json.parseToJsonElement(add.body?.utf8().orEmpty()))
        }
    }
}

package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.DoorAttachmentPolicy
import java.io.ByteArrayInputStream
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class DoorAttachmentRepositoryTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun boundedReaderAcceptsExactLimitButRejectsAdditionalBytes() {
        val max = DoorAttachmentPolicy.maxBytes
        assertNull(DoorAttachmentPolicy.readBytes(ByteArrayInputStream(ByteArray(0))))
        assertEquals(max, DoorAttachmentPolicy.readBytes(ByteArrayInputStream(ByteArray(max)))?.size)
        val oversized = ByteArrayInputStream(ByteArray(max + 29))
        assertNull(DoorAttachmentPolicy.readBytes(oversized))
        assertEquals(28, oversized.available())
    }

    @Test
    fun authenticatedAttachmentContractUsesExactRoutesAndOneMultipartPart() = runTest {
        MockWebServer().use { server ->
            server.start()
            val repo = repository(server)
            server.enqueue(MockResponse.Builder().code(200).body(
                """{"data":{"attachment":{"id":"fixture-pdf","filename":"dimensions.pdf","mime":"application/pdf","bytes":3}}}""",
            ).build())
            val uploaded = repo.uploadAttachment("door-order-1", "dimensions.pdf", "application/pdf", "PDF".toByteArray())
                as AppResult.Success
            assertEquals("fixture-pdf", uploaded.data.id)
            val upload = server.takeRequest()
            assertEquals("POST", upload.method)
            assertEquals("/api/v1/custom-door-orders/door-order-1/files", upload.target)
            assertTrue(upload.body?.utf8()?.contains("name=\"file\"; filename=\"dimensions.pdf\"") == true)

            server.enqueue(MockResponse.Builder().code(200).body("PDF")
                .addHeader("Content-Type", "application/pdf")
                .addHeader("Content-Disposition", "attachment; filename=dimensions.pdf")
                .build())
            val downloaded = repo.downloadAttachment("door-order-1", "fixture-pdf", "backup.pdf") as AppResult.Success
            assertArrayEquals("PDF".toByteArray(), downloaded.data.bytes)
            assertEquals("application/pdf", downloaded.data.mime)
            val request = server.takeRequest()
            assertEquals("GET", request.method)
            assertEquals("/api/v1/custom-door-orders/door-order-1/files/fixture-pdf", request.target)
        }
    }

    @Test
    fun refusesUnsupportedFilesAndNonFileResponses() = runTest {
        MockWebServer().use { server ->
            server.start()
            val repo = repository(server)
            assertTrue(repo.uploadAttachment("order-1", "note.txt", "text/plain", "fixture".toByteArray()) is AppResult.Failure)
            assertTrue(repo.downloadAttachment("bad/path", "file-1", "file.pdf") is AppResult.Failure)
            assertEquals(0, server.requestCount)
            server.enqueue(MockResponse.Builder().code(200).body("<!doctype html>").addHeader("Content-Type", "text/html").build())
            val error = repo.downloadAttachment("order-1", "file-1", "fallback.pdf") as AppResult.Failure
            assertEquals("DOOR_ATTACHMENT_TYPE", error.error.code)
            assertEquals(1, server.requestCount)
        }
    }

    private fun repository(server: MockWebServer): DoorRepositoryImpl {
        val retrofit = Retrofit.Builder().baseUrl(server.url("/api/v1/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType())).build()
        return DoorRepositoryImpl(retrofit.create(DoorApi::class.java), json)
    }
}

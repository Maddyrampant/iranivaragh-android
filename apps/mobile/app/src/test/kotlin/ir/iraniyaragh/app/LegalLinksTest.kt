package ir.iraniyaragh.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URI

class LegalLinksTest {
    @Test
    fun `verified pages are exposed in stable order`() {
        assertEquals(
            listOf(
                "https://iraniyaragh.com/policies/privacy",
                "https://iraniyaragh.com/policies/terms",
                "https://iraniyaragh.com/contact",
            ),
            LegalLinks.all,
        )
    }

    @Test
    fun `every link uses the verified https host`() {
        LegalLinks.all.forEach { value ->
            val uri = URI(value)
            assertEquals("https", uri.scheme)
            assertEquals("iraniyaragh.com", uri.host)
        }
    }

    @Test
    fun `links do not carry query or fragment parameters`() {
        LegalLinks.all.forEach { value ->
            val uri = URI(value)
            assertTrue(uri.query == null)
            assertTrue(uri.fragment == null)
        }
    }
}

package ir.iraniyaragh.core.ui

import ir.iraniyaragh.core.model.ImageSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ImageUrlsTest {
    @Test
    fun upgradesHttpAndProtocolRelativeUrls() {
        assertEquals("https://cdn.example.com/a.webp", ImageUrls.forDisplay("http://cdn.example.com/a.webp"))
        assertEquals("https://cdn.example.com/a.webp", ImageUrls.forDisplay("//cdn.example.com/a.webp"))
    }

    @Test
    fun keepsBlankValuesNull() {
        assertNull(ImageUrls.forDisplay(null))
        assertNull(ImageUrls.forDisplay(" "))
    }

    @Test
    fun selectsFirstNonBlankSource() {
        val sources = listOf(
            ImageSource(" ", 1, 1, "image/webp"),
            ImageSource("http://cdn.example.com/a.webp", 1, 1, "image/webp"),
            ImageSource("https://cdn.example.com/b.webp", 1, 1, "image/webp"),
        )
        assertEquals("https://cdn.example.com/a.webp", ImageUrls.preferred(sources))
    }

    @Test
    fun prefersEarlierVarargUrl() {
        assertEquals("https://cdn.example.com/a.webp", ImageUrls.preferred(null, "http://cdn.example.com/a.webp", "https://cdn.example.com/b.webp"))
    }
}

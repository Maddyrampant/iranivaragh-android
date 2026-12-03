package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.model.Banner
import ir.iraniyaragh.core.model.BlogImage
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaUrlsTest {
    private val origin = "https://iraniyaragh.com"

    @Test
    fun keepsAbsoluteHttpsUrlsUnchanged() {
        val url = "https://cdn.example.com/images/banner.webp"
        assertEquals(url, MediaUrls.resolve(origin, url))
    }

    @Test
    fun upgradesAbsoluteHttpUrlsToHttps() {
        assertEquals(
            "https://cdn.example.com/images/banner.webp",
            MediaUrls.resolve(origin, "http://cdn.example.com/images/banner.webp"),
        )
    }

    @Test
    fun resolvesRootRelativeUrlsAgainstAppOrigin() {
        assertEquals(
            "https://iraniyaragh.com/images/banners/home.webp",
            MediaUrls.resolve(origin, "/images/banners/home.webp"),
        )
    }

    @Test
    fun resolvesProtocolRelativeUrlsWithOriginScheme() {
        assertEquals("https://cdn.example.com/a.webp", MediaUrls.resolve(origin, "//cdn.example.com/a.webp"))
    }

    @Test
    fun resolvesPathRelativeUrlsAgainstAppOrigin() {
        assertEquals("https://iraniyaragh.com/media/a.webp", MediaUrls.resolve("$origin/", "media/a.webp"))
    }

    @Test
    fun leavesBlankUrlsBlank() {
        assertEquals(null, MediaUrls.resolve(origin, " "))
    }

    @Test
    fun normalizesBannerImageUrl() {
        val banner = Banner("", "", null, "", "", "", "/images/a.webp", 1, 1)
        assertEquals("https://iraniyaragh.com/images/a.webp", banner.withOrigin(origin).imageUrl)
    }

    @Test
    fun normalizesBlogCoverUrl() {
        val cover = BlogImage("http://cdn.example.com/a.webp", 1, 1, "alt")
        assertEquals("https://cdn.example.com/a.webp", cover.withOrigin(origin).url)
    }
}

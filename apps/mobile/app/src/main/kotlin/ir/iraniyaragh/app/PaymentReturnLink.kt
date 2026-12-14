package ir.iraniyaragh.app

import java.net.URI
import java.net.URISyntaxException
import java.util.Locale

/** Parses the website's canonical return route; payment state never comes from the incoming link. */
object PaymentReturnLink {
    private val hosts = setOf("iraniyaragh.com", "www.iraniyaragh.com")
    private val orderPath = Regex("/payment/([A-Za-z0-9][A-Za-z0-9_-]{0,127})/result")

    fun parse(link: String?): String? {
        if (link.isNullOrBlank() || link.length > 512) return null
        val uri = try {
            URI(link)
        } catch (_: URISyntaxException) {
            return null
        }
        if (!uri.scheme.equals("https", ignoreCase = true) ||
            uri.host?.lowercase(Locale.ROOT) !in hosts ||
            uri.rawUserInfo != null || uri.port !in setOf(-1, 443) ||
            uri.rawQuery != null || uri.rawFragment != null
        ) return null
        return orderPath.matchEntire(uri.rawPath.orEmpty())?.groupValues?.get(1)
    }
}

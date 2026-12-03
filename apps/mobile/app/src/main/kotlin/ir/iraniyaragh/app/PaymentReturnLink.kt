package ir.iraniyaragh.app

import android.net.Uri

object PaymentReturnLink {
    private val hosts = setOf("iraniyaragh.com", "www.iraniyaragh.com")

    fun parse(uri: Uri?): String? {
        if (uri == null || uri.scheme?.lowercase() != "https") return null
        val host = uri.host?.lowercase() ?: return null
        if (host !in hosts) return null
        val segments = uri.pathSegments
        if (segments.size != 3) return null
        if (segments[0] != "payment" || segments[2] != "result") return null
        val orderId = Uri.decode(segments[1])
        return orderId.takeIf { it.isNotBlank() }
    }
}

package ir.iraniyaragh.core.network

import java.nio.charset.StandardCharsets
import java.security.MessageDigest

internal object Phase5Keys {
    fun stable(kind: String, scope: String, fingerprint: String): String {
        val raw = "$kind:$scope:$fingerprint".toByteArray(StandardCharsets.UTF_8)
        val digest = MessageDigest.getInstance("SHA-256").digest(raw)
        val hex = "0123456789abcdef"
        return buildString(digest.size * 2 + 3) {
            append("p5-")
            digest.forEach { byte ->
                val value = byte.toInt() and 0xff
                append(hex[value ushr 4])
                append(hex[value and 0x0f])
            }
        }
    }
}

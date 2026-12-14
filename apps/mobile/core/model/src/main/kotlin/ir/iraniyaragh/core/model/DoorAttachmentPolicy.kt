package ir.iraniyaragh.core.model

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.Locale

/** Matches the customer custom-door upload contract. The server still inspects and scans every file. */
object DoorAttachmentPolicy {
    const val maxBytes = 8 * 1024 * 1024
    val mimeTypes = setOf("image/jpeg", "image/png", "image/webp", "application/pdf")
    private val idPattern = Regex("[A-Za-z0-9_-]{1,191}")

    fun isValidId(value: String) = idPattern.matches(value)

    fun mimeType(value: String?): String? =
        value?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT)?.takeIf { it in mimeTypes }

    /** Reads at most the allowed size plus one sentinel byte. Null means empty or too large. */
    fun readBytes(input: InputStream): ByteArray? {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var remaining = maxBytes
        while (remaining > 0) {
            val read = input.read(buffer, 0, minOf(buffer.size, remaining))
            if (read < 0) return output.toByteArray().takeIf { it.isNotEmpty() }
            if (read == 0) {
                val byte = input.read()
                if (byte < 0) return output.toByteArray().takeIf { it.isNotEmpty() }
                output.write(byte)
                remaining--
            } else {
                output.write(buffer, 0, read)
                remaining -= read
            }
        }
        return if (input.read() == -1) output.toByteArray() else null
    }
}

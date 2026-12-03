package ir.iraniyaragh.core.ui

import ir.iraniyaragh.core.model.ImageSource

object ImageUrls {
    fun forDisplay(raw: String?): String? {
        val value = raw?.trim().takeUnless { it.isNullOrEmpty() } ?: return null
        return when {
            value.startsWith("https://", ignoreCase = true) -> value
            value.startsWith("http://", ignoreCase = true) -> value.replaceFirst("http://", "https://", ignoreCase = true)
            value.startsWith("//") -> "https:$value"
            else -> value
        }
    }

    fun preferred(sources: List<ImageSource>?): String? =
        sources?.asSequence().orEmpty().map { forDisplay(it.url) }.firstOrNull { !it.isNullOrBlank() }

    fun preferred(vararg urls: String?): String? = urls.asSequence().map(::forDisplay).firstOrNull { !it.isNullOrBlank() }
}

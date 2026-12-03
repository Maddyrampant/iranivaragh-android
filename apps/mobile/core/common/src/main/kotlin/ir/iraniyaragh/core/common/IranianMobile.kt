package ir.iraniyaragh.core.common

object IranianMobile {
    private val nationalPattern = Regex("9[0-9]{9}")

    fun normalize(input: String): String? {
        val latin = Persian.toLatinDigits(input).trim()
        val digits = latin.filter(Char::isDigit)
        val national = when {
            digits.length == 10 && digits.startsWith("9") -> digits
            digits.length == 11 && digits.startsWith("09") -> digits.drop(1)
            digits.length == 12 && digits.startsWith("98") -> digits.drop(2)
            digits.length == 13 && digits.startsWith("0098") -> digits.drop(4)
            else -> return null
        }
        return if (nationalPattern.matches(national)) "+98$national" else null
    }
}

data class AppDispatchers(
    val main: kotlinx.coroutines.CoroutineDispatcher,
    val io: kotlinx.coroutines.CoroutineDispatcher,
    val default: kotlinx.coroutines.CoroutineDispatcher,
)

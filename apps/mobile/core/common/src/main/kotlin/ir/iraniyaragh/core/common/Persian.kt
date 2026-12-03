package ir.iraniyaragh.core.common

import java.math.BigInteger

object Persian {
    private val arabicToLatin = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    private val persianToLatin = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun toLatinDigits(input: String): String = buildString(input.length) {
        input.forEach { char ->
            val index = arabicToLatin.indexOf(char).takeIf { it >= 0 }
                ?: persianToLatin.indexOf(char).takeIf { it >= 0 }
            append(if (index == null) char else ('0'.code + index).toChar())
        }
    }

    fun toPersianDigits(input: String): String = buildString(input.length) {
        input.forEach { char ->
            append(if (char in '0'..'9') ('۰'.code + (char - '0')).toChar() else char)
        }
    }

    fun formatNumber(value: Long): String = formatDigits(value.toString())

    fun formatNumber(value: BigInteger): String = formatDigits(value.toString())

    private fun formatDigits(latin: String): String {
        val sign = if (latin.startsWith('-')) "-" else ""
        val unsigned = if (sign.isEmpty()) latin else latin.drop(1)
        val grouped = unsigned.reversed().chunked(3).joinToString("٬").reversed()
        return toPersianDigits(sign + grouped)
    }
}

object MoneyFormatter {
    const val RIALS_PER_TOMAN: Int = 10

    fun irr(amount: BigInteger, label: String = "ریال"): String = "${Persian.formatNumber(amount)} $label"

    fun toman(amount: BigInteger, label: String = "تومان"): String {
        val negative = amount.signum() < 0
        val absolute = amount.abs()
        val whole = absolute.divide(BigInteger.valueOf(RIALS_PER_TOMAN.toLong()))
        val tenth = absolute.mod(BigInteger.valueOf(RIALS_PER_TOMAN.toLong())).toInt()
        val prefix = if (negative) "-" else ""
        val fraction = if (tenth == 0) "" else "٫${Persian.toPersianDigits(tenth.toString())}"
        return "$prefix${Persian.formatNumber(whole)}$fraction $label"
    }
}

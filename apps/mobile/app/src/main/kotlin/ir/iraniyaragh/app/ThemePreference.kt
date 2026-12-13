package ir.iraniyaragh.app

import androidx.annotation.StringRes

enum class ThemePreference(val stored: Int, @StringRes val labelRes: Int) {
    SYSTEM(0, R.string.theme_settings_system),
    LIGHT(1, R.string.theme_settings_light),
    DARK(2, R.string.theme_settings_dark);

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }

    companion object {
        fun fromStored(value: Int): ThemePreference = entries.firstOrNull { it.stored == value } ?: SYSTEM
    }
}

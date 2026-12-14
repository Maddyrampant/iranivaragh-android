package ir.iraniyaragh.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_settings")

data class AppSettings(
    val themeMode: Int = 0,
    val notificationsEnabled: Boolean = true,
)

@Singleton
class SettingsDataStore @Inject constructor(@ApplicationContext private val context: Context) {
    private val themeModeKey = intPreferencesKey("theme_mode")
    private val notificationsKey = booleanPreferencesKey("notifications_enabled")
    private val searchHistoryKey = stringPreferencesKey("search_history")
    private val guestWishlistKey = stringPreferencesKey("guest_wishlist_slugs")
    private val guestCouponKey = stringPreferencesKey("guest_coupon_draft")
    private val comparisonKey = stringPreferencesKey("product_comparison_slugs")

    val comparisonSlugs: Flow<List<String>> = context.appDataStore.data.map { preferences ->
        comparisonSelection(preferences[comparisonKey])
    }

    suspend fun toggleComparison(slug: String): Boolean {
        if (!validComparisonSlug(slug)) return false
        var accepted = false
        context.appDataStore.edit { preferences ->
            val current = comparisonSelection(preferences[comparisonKey])
            val next = when {
                slug in current -> current - slug
                current.size < 4 -> current + slug
                else -> return@edit
            }
            accepted = true
            preferences[comparisonKey] = next.joinToString("\n")
        }
        return accepted
    }

    suspend fun removeComparison(slug: String) {
        context.appDataStore.edit { preferences ->
            preferences[comparisonKey] = (comparisonSelection(preferences[comparisonKey]) - slug).joinToString("\n")
        }
    }

    suspend fun clearComparison() {
        context.appDataStore.edit { it.remove(comparisonKey) }
    }

    private fun comparisonSelection(raw: String?): List<String> =
        raw.orEmpty().lineSequence().filter(::validComparisonSlug).distinct().take(4).toList()

    private fun validComparisonSlug(slug: String): Boolean =
        slug.length in 1..250 && slug.matches(Regex("[\\p{L}\\p{N}]+(?:-[\\p{L}\\p{N}]+)*"))


    val settings: Flow<AppSettings> = context.appDataStore.data.map { preferences ->
        AppSettings(
            themeMode = preferences[themeModeKey] ?: 0,
            notificationsEnabled = preferences[notificationsKey] != false,
        )
    }

    val searchHistory: Flow<List<String>> = context.appDataStore.data.map { preferences ->
        preferences[searchHistoryKey].orEmpty().split('\n').filter(String::isNotBlank).take(12)
    }

    suspend fun setThemeMode(mode: Int) {
        context.appDataStore.edit { it[themeModeKey] = mode }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.appDataStore.edit { it[notificationsKey] = enabled }
    }

    suspend fun rememberSearch(query: String) {
        val normalized = query.trim()
        if (normalized.length < 2) return
        context.appDataStore.edit { preferences ->
            val existing = preferences[searchHistoryKey].orEmpty().split('\n').filter { it != normalized }
            preferences[searchHistoryKey] = (listOf(normalized) + existing).take(12).joinToString("\n")
        }
    }

    suspend fun clearSearchHistory() {
        context.appDataStore.edit { it.remove(searchHistoryKey) }
    }

    val guestCouponDraft: Flow<String?> = context.appDataStore.data.map { it[guestCouponKey] }

    suspend fun writeGuestCouponDraft(code: String?, stillGuest: () -> Boolean) {
        context.appDataStore.edit { preferences ->
            if (stillGuest()) {
                if (code == null) preferences.remove(guestCouponKey)
                else preferences[guestCouponKey] = code
            }
        }
    }

    suspend fun takeGuestCouponDraft(stillOwnsCart: () -> Boolean): String? {
        var draft: String? = null
        context.appDataStore.edit { preferences ->
            if (stillOwnsCart()) draft = preferences.remove(guestCouponKey)
        }
        return draft
    }

    val guestWishlistSlugs: Flow<List<String>> = context.appDataStore.data.map { preferences ->
        preferences[guestWishlistKey].orEmpty().split('\n').filter(String::isNotBlank).distinct()
    }

    suspend fun setGuestWishlistSlug(slug: String, enabled: Boolean) {
        val normalized = slug.trim()
        if (normalized.isBlank()) return
        context.appDataStore.edit { preferences ->
            val existing = preferences[guestWishlistKey].orEmpty().split('\n').filter { it.isNotBlank() && it != normalized }
            preferences[guestWishlistKey] = if (enabled) {
                (listOf(normalized) + existing).take(200).joinToString("\n")
            } else {
                existing.joinToString("\n")
            }
        }
    }

    suspend fun clearGuestWishlistIfUnchanged(expected: List<String>, ownsSession: () -> Boolean) {
        context.appDataStore.edit { preferences ->
            val current = preferences[guestWishlistKey].orEmpty().split('\n').filter(String::isNotBlank).distinct()
            if (ownsSession() && current == expected) preferences.remove(guestWishlistKey)
        }
    }
}

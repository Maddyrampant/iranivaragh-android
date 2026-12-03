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

    suspend fun clearGuestWishlist() {
        context.appDataStore.edit { it.remove(guestWishlistKey) }
    }
}

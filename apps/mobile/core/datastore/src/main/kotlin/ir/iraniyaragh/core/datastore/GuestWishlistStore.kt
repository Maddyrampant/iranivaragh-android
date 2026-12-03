package ir.iraniyaragh.core.datastore

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

interface GuestWishlistStore {
    val slugs: Flow<List<String>>
    suspend fun set(slug: String, enabled: Boolean)
    suspend fun clear()
}

@Singleton
class DataStoreGuestWishlistStore @Inject constructor(
    private val settings: SettingsDataStore,
) : GuestWishlistStore {
    override val slugs: Flow<List<String>> = settings.guestWishlistSlugs

    override suspend fun set(slug: String, enabled: Boolean) = settings.setGuestWishlistSlug(slug, enabled)

    override suspend fun clear() = settings.clearGuestWishlist()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class GuestWishlistModule {
    @Binds
    abstract fun bindGuestWishlistStore(store: DataStoreGuestWishlistStore): GuestWishlistStore
}

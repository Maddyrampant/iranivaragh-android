package ir.iraniyaragh.core.datastore

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/** The single local guest draft is never associated with a customer until their account cart is ready. */
interface GuestCouponDraftStore {
    val draft: Flow<String?>
    suspend fun write(code: String?, stillGuest: () -> Boolean)
    suspend fun takeIfReady(stillOwnsCart: () -> Boolean): String?
}

@Singleton
class LocalGuestCouponDraftStore @Inject constructor(
    private val settings: SettingsDataStore,
) : GuestCouponDraftStore {
    override val draft get() = settings.guestCouponDraft
    override suspend fun write(code: String?, stillGuest: () -> Boolean) = settings.writeGuestCouponDraft(code, stillGuest)
    override suspend fun takeIfReady(stillOwnsCart: () -> Boolean) = settings.takeGuestCouponDraft(stillOwnsCart)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class GuestCouponDraftModule {
    @Binds abstract fun guestCouponDraft(store: LocalGuestCouponDraftStore): GuestCouponDraftStore
}

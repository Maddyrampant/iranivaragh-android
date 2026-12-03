package ir.iraniyaragh.core.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import ir.iraniyaragh.core.model.AccessToken
import ir.iraniyaragh.core.model.InstanceId
import ir.iraniyaragh.core.model.NativeSession
import ir.iraniyaragh.core.model.RefreshToken
import ir.iraniyaragh.core.model.StoredSession
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

interface SessionTokenStore {
    var accessToken: AccessToken?
    fun getOrCreateInstanceId(): InstanceId
    fun establishSession(session: NativeSession): StoredSession
    fun updateSession(session: NativeSession): StoredSession?
    fun readSession(): StoredSession?
    fun clear()
}

internal interface SecureKeyValueStore {
    fun get(key: String): String?
    fun put(key: String, value: String)
    fun clear()
}

internal class SharedPreferencesSecureKeyValueStore(
    private val preferences: SharedPreferences,
) : SecureKeyValueStore {
    override fun get(key: String): String? = preferences.getString(key, null)

    override fun put(key: String, value: String) {
        preferences.edit().putString(key, value).apply()
    }

    override fun clear() {
        preferences.edit().clear().apply()
    }
}

@Singleton
class KeystoreTokenStore internal constructor(
    private val store: SecureKeyValueStore,
) : SessionTokenStore {
    @Inject
    constructor(@ApplicationContext context: Context) : this(createSecureStore(context))

    @Volatile
    private var memoryAccessToken: AccessToken? = null

    override var accessToken: AccessToken?
        get() = memoryAccessToken
        set(value) { memoryAccessToken = value }

    override fun getOrCreateInstanceId(): InstanceId {
        val existing = store.get(INSTANCE_ID)?.takeIf(InstanceId::isCanonical)
        if (existing != null) return InstanceId(existing)
        val generated = InstanceId.generate()
        store.put(INSTANCE_ID, generated.value)
        return generated
    }

    override fun establishSession(session: NativeSession): StoredSession {
        val instanceId = getOrCreateInstanceId()
        val stored = StoredSession(
            refreshToken = session.refreshToken,
            instanceId = instanceId,
            refreshExpiresAt = session.refreshExpiresAt,
            generation = UUID.randomUUID().toString(),
            userId = session.principal.userId,
        )
        write(stored)
        memoryAccessToken = session.accessToken
        return stored
    }

    override fun updateSession(session: NativeSession): StoredSession? {
        val current = readSession() ?: return null
        val updated = current.copy(
            refreshToken = session.refreshToken,
            refreshExpiresAt = session.refreshExpiresAt,
            userId = session.principal.userId,
        )
        write(updated)
        memoryAccessToken = session.accessToken
        return updated
    }

    override fun readSession(): StoredSession? {
        val token = store.get(REFRESH_TOKEN)?.takeIf(RefreshToken::isCanonical)
        val instanceId = store.get(INSTANCE_ID)?.takeIf(InstanceId::isCanonical)
        val expiresAt = store.get(REFRESH_EXPIRES_AT)?.let { runCatching { Instant.parse(it) }.getOrNull() }
        val generation = store.get(GENERATION)
        val userId = store.get(USER_ID)
        if (token == null || instanceId == null || expiresAt == null || generation == null || userId == null) {
            clear()
            return null
        }
        return StoredSession(RefreshToken(token), InstanceId(instanceId), expiresAt, generation, userId)
    }

    override fun clear() {
        memoryAccessToken = null
        store.clear()
    }

    private fun write(session: StoredSession) {
        store.put(REFRESH_TOKEN, session.refreshToken.value)
        store.put(INSTANCE_ID, session.instanceId.value)
        store.put(REFRESH_EXPIRES_AT, session.refreshExpiresAt.toString())
        store.put(GENERATION, session.generation)
        store.put(USER_ID, session.userId)
    }

    private companion object {
        const val REFRESH_TOKEN = "refresh_token"
        const val INSTANCE_ID = "instance_id"
        const val REFRESH_EXPIRES_AT = "refresh_expires_at"
        const val GENERATION = "login_generation"
        const val USER_ID = "user_id"

        fun createSecureStore(context: Context): SecureKeyValueStore {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            return SharedPreferencesSecureKeyValueStore(
                EncryptedSharedPreferences.create(
                    context,
                    "ir_secure_session",
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
                ),
            )
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SecurityModule {
    @Binds
    abstract fun bindSessionTokenStore(store: KeystoreTokenStore): SessionTokenStore
}

package ir.iraniyaragh.core.security

import ir.iraniyaragh.core.model.AccessToken
import ir.iraniyaragh.core.model.CustomerPrincipal
import ir.iraniyaragh.core.model.InstanceId
import ir.iraniyaragh.core.model.NativeSession
import ir.iraniyaragh.core.model.RefreshToken
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

internal class FakeSecureKeyValueStore : SecureKeyValueStore {
    val values = LinkedHashMap<String, String>()

    override fun get(key: String): String? = values[key]

    override fun put(key: String, value: String) {
        values[key] = value
    }

    override fun clear() {
        values.clear()
    }
}

class SessionTokenStoreTest {
    private fun session(refresh: RefreshToken = RefreshToken.generate(), userId: String = "user-1") = NativeSession(
        accessToken = AccessToken("jwt-not-a-real-token"),
        refreshToken = refresh,
        refreshExpiresAt = Instant.parse("2026-12-29T12:00:00Z"),
        principal = CustomerPrincipal(
            userId = userId,
            sessionId = "session-1",
            authenticatedAt = Instant.parse("2026-11-29T12:00:00Z"),
            accessExpiresAt = Instant.parse("2026-11-29T12:10:00Z"),
        ),
    )

    @Test
    fun instanceIdIsCanonicalStableAndNeverLogged() {
        val secure = FakeSecureKeyValueStore()
        val store = KeystoreTokenStore(secure)
        val first = store.getOrCreateInstanceId()
        assertEquals(43, first.value.length)
        assertTrue(InstanceId.isCanonical(first.value))
        assertFalse(first.toString().contains(first.value))
        assertEquals(first, store.getOrCreateInstanceId())
        assertEquals(first.value, secure.values["instance_id"])
    }

    @Test
    fun accessTokenStaysInMemoryWhileRefreshMaterialIsEncryptedStoreOnly() {
        val secure = FakeSecureKeyValueStore()
        val store = KeystoreTokenStore(secure)
        val established = store.establishSession(session())
        assertFalse(secure.values.values.any { it.contains("jwt-not-a-real-token") })
        assertEquals("jwt-not-a-real-token", store.accessToken?.value)
        assertTrue(secure.values.getValue("refresh_token").isNotBlank())
        assertTrue(InstanceId.isCanonical(secure.values.getValue("instance_id")))
        assertEquals(established, store.readSession())
        assertFalse(established.toString().contains(established.refreshToken.value))
        assertFalse(established.toString().contains("jwt-not-a-real-token"))
    }

    @Test
    fun refreshRotationPreservesLoginGenerationAndAccountBinding() {
        val store = KeystoreTokenStore(FakeSecureKeyValueStore())
        val original = store.establishSession(session())
        val rotated = store.updateSession(original.generation, session(RefreshToken.generate()))!!
        assertEquals(original.generation, rotated.generation)
        assertEquals(original.userId, rotated.userId)
        assertNotEquals(original.refreshToken, rotated.refreshToken)
        assertEquals(rotated, store.readSession())
    }

    @Test
    fun staleGenerationCannotRotateOrClearAReplacementSession() {
        val store = KeystoreTokenStore(FakeSecureKeyValueStore())
        val first = store.establishSession(session())
        val next = session(userId = "user-2")
        val second = store.establishSession(next)
        assertEquals(SessionAuthorization(second.generation, next.accessToken), store.authorization())
        assertNull(store.updateSession(first.generation, session()))
        assertNull(store.updateSession(second.generation, session()))
        assertFalse(store.clearIfCurrent(first.generation))
        assertEquals(second, store.readSession())
        assertTrue(store.clearIfCurrent(second.generation))
        assertEquals(SessionAuthorization(null, null), store.authorization())
    }

    @Test
    fun signedOutAuthorizationDoesNotRotateTheInstallationIdentifier() {
        val store = KeystoreTokenStore(FakeSecureKeyValueStore())
        val installation = store.getOrCreateInstanceId()
        assertEquals(SessionAuthorization(null, null), store.authorization())
        assertEquals(installation, store.getOrCreateInstanceId())
    }

    @Test
    fun clearRemovesEveryPersistedAndMemoryCredential() {
        val secure = FakeSecureKeyValueStore()
        val store = KeystoreTokenStore(secure)
        store.establishSession(session())
        store.clear()
        assertTrue(secure.values.isEmpty())
        assertNull(store.accessToken)
        assertNull(store.readSession())
        assertTrue(store.getOrCreateInstanceId().value.isNotBlank())
    }

    @Test
    fun corruptRefreshMaterialFailsClosed() {
        val secure = FakeSecureKeyValueStore()
        val store = KeystoreTokenStore(secure)
        store.establishSession(session())
        secure.values["refresh_token"] = "short"
        assertNull(store.readSession())
        assertTrue(secure.values.isEmpty())
        assertNull(store.accessToken)
    }
}

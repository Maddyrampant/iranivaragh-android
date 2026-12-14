package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.InstanceId
import ir.iraniyaragh.core.model.OtpCode
import ir.iraniyaragh.core.model.OtpDeliveryStatus
import ir.iraniyaragh.core.model.RefreshToken
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.MediaType.Companion.toMediaType
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class NativeSignInContractTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun nativeLoginRefreshAndLogoutUseTheSameInstanceWithoutWebCookies() = runTest {
        MockWebServer().use { server ->
            server.start()
            val repo = repository(server)
            val instance = InstanceId.generate()
            val initial = RefreshToken.generate()
            val rotated = RefreshToken.generate()
            server.reply("""{"data":{"challengeId":"fixture-challenge","expiresInSeconds":300,"resendAfterSeconds":60,"deliveryStatus":"accepted"}}""")
            server.reply(session(initial))
            server.reply(session(rotated))
            server.reply("""{"data":{}}""")

            val challenge = (repo.requestOtp("+989000000001", instance) as AppResult.Success).data
            assertEquals(OtpDeliveryStatus.ACCEPTED, challenge.deliveryStatus)
            val login = (repo.verifyOtp(challenge.challengeId, OtpCode("112233"), "Fixture", instance) as AppResult.Success).data
            assertEquals(initial, login.refreshToken)
            val refreshed = (repo.refresh(login.refreshToken, instance) as AppResult.Success).data
            assertEquals(rotated, refreshed.refreshToken)
            assertEquals(login.principal.userId, refreshed.principal.userId)
            assertTrue(repo.logout(refreshed.refreshToken, instance) is AppResult.Success)

            server.check("auth/customer/otp/request", instance, mapOf("client" to "CUSTOMER_NATIVE_ANDROID", "mobile" to "+989000000001"))
            server.check("auth/customer/otp/verify", instance, mapOf("client" to "CUSTOMER_NATIVE_ANDROID", "challengeId" to "fixture-challenge", "code" to "112233", "deviceName" to "Fixture"))
            server.check("auth/native/refresh", instance, mapOf("refreshToken" to initial.value))
            server.check("auth/native/logout", instance, mapOf("refreshToken" to rotated.value))
            assertEquals(4, server.requestCount)
        }
    }

    @Test
    fun staffSessionResponseIsNotAcceptedAsCustomerLogin() = runTest {
        MockWebServer().use { server ->
            server.start()
            val instance = InstanceId.generate()
            server.reply(session(RefreshToken.generate(), level = "STAFF_MFA"))
            val result = repository(server).verifyOtp("fixture-challenge", OtpCode("112233"), "Fixture", instance)
            assertTrue(result is AppResult.Failure)
            assertEquals("CONTRACT_VIOLATION", (result as AppResult.Failure).error.code)
            assertEquals(1, server.requestCount)
        }
    }

    private fun MockWebServer.reply(body: String) {
        enqueue(MockResponse.Builder().code(200).addHeader("Content-Type", "application/json").body(body).build())
    }

    private fun MockWebServer.check(path: String, instance: InstanceId, fields: Map<String, String>) {
        val request = checkNotNull(takeRequest(2, TimeUnit.SECONDS))
        assertEquals("POST", request.method)
        assertEquals("/api/v1/$path", request.target)
        assertEquals("no-store", request.headers["Cache-Control"])
        assertNull(request.headers["Cookie"])
        assertNull(request.headers["Authorization"])
        assertEquals((fields + ("instanceId" to instance.value)).mapValues { JsonPrimitive(it.value) },
            json.parseToJsonElement(request.body!!.utf8()).jsonObject.toMap())
    }

    private fun repository(server: MockWebServer): AuthRepositoryImpl {
        val retrofit = Retrofit.Builder().baseUrl(server.url("/api/v1/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType())).build()
        val api = retrofit.create(AuthApi::class.java)
        return AuthRepositoryImpl(api, api, json)
    }

    private fun session(token: RefreshToken, level: String = "CUSTOMER_OTP") =
        """{"data":{"accessToken":"fixture-bearer","tokenType":"Bearer","expiresInSeconds":600,"refreshToken":"${token.value}","refreshExpiresAt":"2026-12-20T00:00:00Z","principal":{"userId":"fixture-user","sessionId":"fixture-session","authenticationLevel":"$level","permissions":[],"authenticatedAt":"2026-12-14T00:00:00Z","accessExpiresAt":"2026-12-14T00:10:00Z"}}}"""
}

package ir.iraniyaragh.core.network

import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Named

private const val SECURE_TOKEN_COOKIE = "__Host-iranyaragh_guest_cart"
private const val SECURE_CSRF_COOKIE = "__Host-iranyaragh_guest_csrf"
private const val TOKEN_COOKIE = "iranyaragh_guest_cart"
private const val CSRF_COOKIE = "iranyaragh_guest_csrf"

private val guestCookieNames = setOf(SECURE_TOKEN_COOKIE, SECURE_CSRF_COOKIE, TOKEN_COOKIE, CSRF_COOKIE)
private val csrfCookieNames = listOf(SECURE_CSRF_COOKIE, CSRF_COOKIE)

class GuestCartCookieJar @Inject constructor() : CookieJar {
    private val lock = Any()
    private val cookies = LinkedHashMap<String, Cookie>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        synchronized(lock) {
            cookies.filter { it.name in guestCookieNames }.forEach { cookie ->
                if (cookie.expiresAt <= System.currentTimeMillis()) {
                    this.cookies.remove(cookie.name)
                } else {
                    this.cookies[cookie.name] = cookie
                }
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> = synchronized(lock) {
        val now = System.currentTimeMillis()
        cookies.values.filter { it.expiresAt > now }.filter { it.matches(url) }
    }

    fun csrfToken(): String? = synchronized(lock) {
        csrfCookieNames.firstNotNullOfOrNull { name -> cookies[name]?.value }
    }

    fun hasGuestSession(): Boolean = synchronized(lock) {
        cookies.keys.any { it in setOf(SECURE_TOKEN_COOKIE, TOKEN_COOKIE) }
    }

    internal fun guestSessionSnapshot(): List<Cookie> = synchronized(lock) { cookies.values.toList() }

    internal fun clearIfGuestSession(original: List<Cookie>) = synchronized(lock) {
        if (cookies.values.toList() == original) cookies.clear()
    }

    fun clear() = synchronized(lock) { cookies.clear() }
}

class GuestCartProofInterceptor @Inject constructor(
    private val cookieJar: GuestCartCookieJar,
    @Named("appOrigin") private val appOrigin: String,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val path = request.url.encodedPath
        val isGuestCart = path.contains("/guest-cart")
        val isMerge = path.endsWith("/cart/merge-guest")
        if (!isGuestCart && !isMerge) return chain.proceed(request)

        val builder = request.newBuilder().header("Origin", appOrigin)
        val requiresProof = isGuestCart && !path.endsWith("/guest-cart/session") && request.method != "GET"
        if (requiresProof || (isMerge && cookieJar.hasGuestSession())) {
            cookieJar.csrfToken()?.let { builder.header("X-CSRF-Token", it) }
        }
        return chain.proceed(builder.build())
    }
}

package ir.iraniyaragh.core.network

import okhttp3.Interceptor
import javax.inject.Inject
import okhttp3.Response
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

internal class CartSessionChangedException : IOException("Customer session changed")

class IdempotentRetryInterceptor @Inject constructor() : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (request.method != "GET" && request.method != "HEAD") return chain.proceed(request)

        var attempt = 0
        while (true) {
            try {
                val response = chain.proceed(request)
                val transientFailure = response.code in 500..599 && response.code != 501
                if (!transientFailure || attempt >= MAX_ATTEMPTS - 1) return response
                response.close()
                attempt++
                Thread.sleep(RETRY_DELAY_MS * attempt)
            } catch (error: IOException) {
                if (error is CartSessionChangedException || attempt >= MAX_ATTEMPTS - 1) throw error
                attempt++
                Thread.sleep(RETRY_DELAY_MS * attempt)
            }
        }
    }

    private companion object {
        const val MAX_ATTEMPTS = 5
        const val RETRY_DELAY_MS = 300L
    }
}

class RequestHeaderInterceptor @Inject constructor() : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder()
            .header("Accept-Language", "fa")
            .header("X-Request-Id", UUID.randomUUID().toString())
            .build()
        return chain.proceed(request)
    }
}

class CatalogETagInterceptor @Inject constructor() : Interceptor {
    private val etags = ConcurrentHashMap<String, String>()

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val path = request.url.encodedPath
        val isPublicCatalog = path.contains("/catalog/") && !path.contains("/admin/")
        if (!isPublicCatalog) return chain.proceed(request)

        val key = path + request.url.encodedQuery
        val cachedTag = etags[key]
        val conditionalRequest = if (cachedTag == null) {
            request
        } else {
            request.newBuilder().header("If-None-Match", cachedTag).build()
        }
        val response = chain.proceed(conditionalRequest)
        val newTag = response.header("ETag")
        val publicResponse = response.header("Cache-Control").orEmpty().contains("public")
        when {
            response.code == 304 && cachedTag == null -> etags.remove(key)
            newTag != null && publicResponse && response.isSuccessful -> etags[key] = newTag
            !response.isSuccessful && response.code != 304 -> etags.remove(key)
        }
        return response
    }
}

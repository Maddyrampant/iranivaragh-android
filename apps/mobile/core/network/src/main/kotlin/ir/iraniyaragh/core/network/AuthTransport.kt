package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.InstanceId
import ir.iraniyaragh.core.model.NativeSession
import ir.iraniyaragh.core.model.SessionEvent
import ir.iraniyaragh.core.model.SessionEventBus
import ir.iraniyaragh.core.model.SessionEventReason
import ir.iraniyaragh.core.model.SessionIdentity
import ir.iraniyaragh.core.model.SessionManager
import ir.iraniyaragh.core.model.StoredSession
import ir.iraniyaragh.core.network.dto.NativeCredentialsDto
import ir.iraniyaragh.core.security.SessionTokenStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import java.util.concurrent.Callable
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.FutureTask
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

internal class AuthRequestMetadata(
    val isPublicAuthEndpoint: Boolean,
    val generation: String?,
) {
    val attempts: AtomicInteger = AtomicInteger()
}

private fun String.isPublicAuthEndpoint(): Boolean =
    contains("/auth/customer/otp/") || contains("/auth/native/") ||
        endsWith("/auth/refresh") || endsWith("/auth/logout")

class AuthorizationInterceptor @Inject constructor(
    private val store: SessionTokenStore,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val auth = store.authorization()
        val expected = request.tag(SessionIdentity::class.java)
        if (expected != null && expected.generation != auth.generation) throw CartSessionChangedException()
        val metadata = request.tag(AuthRequestMetadata::class.java)
            ?: AuthRequestMetadata(
                isPublicAuthEndpoint = request.url.encodedPath.isPublicAuthEndpoint(),
                generation = auth.generation,
            )
        val builder = request.newBuilder().tag(AuthRequestMetadata::class.java, metadata)
        if (!metadata.isPublicAuthEndpoint && metadata.generation == auth.generation) {
            auth.accessToken?.let { builder.header("Authorization", "Bearer ${it.value}") }
        }
        return chain.proceed(builder.build())
    }
}

interface RefreshCoordinator {
    fun refreshOnce(expectedGeneration: String? = null): AppResult<NativeSession>
}

class SessionAuthenticator @Inject constructor(
    private val store: SessionTokenStore,
    private val coordinator: RefreshCoordinator,
) : Authenticator {
    override fun authenticate(route: Route?, response: Response): Request? {
        val metadata = response.request.tag(AuthRequestMetadata::class.java) ?: return null
        if (metadata.isPublicAuthEndpoint) return null
        val current = store.readSession() ?: return null
        if (metadata.generation == null || metadata.generation != current.generation) return null
        if (metadata.attempts.getAndIncrement() != 0) return null

        val refreshed = coordinator.refreshOnce(current.generation)
        if (refreshed is AppResult.Failure) return null
        val updated = store.authorization()
        if (updated.generation != current.generation) return null
        val accessToken = updated.accessToken ?: return null
        return response.request.newBuilder()
            .header("Authorization", "Bearer ${accessToken.value}")
            .build()
    }
}

interface TokenRefresher {
    fun refresh(credentials: StoredSession): AppResult<NativeSession>
}

@Singleton
class RetrofitTokenRefresher @Inject constructor(
    @Named("native") private val api: AuthApi,
    private val json: Json,
) : TokenRefresher {
    override fun refresh(credentials: StoredSession): AppResult<NativeSession> = kotlinx.coroutines.runBlocking {
        executeEnvelope(
            json = json,
            call = {
                api.refresh(
                    NativeCredentialsDto(
                        refreshToken = credentials.refreshToken,
                        instanceId = credentials.instanceId,
                    ),
                )
            },
            transform = { it.toDomain() },
        )
    }
}

@Singleton
class SingleFlightRefreshCoordinator @Inject constructor(
    private val refresher: TokenRefresher,
    private val store: SessionTokenStore,
    private val events: SessionEventBus,
) : RefreshCoordinator {
    private var executor: Executor = newRefreshExecutor()
    private val lock = Any()
    private val flights = mutableMapOf<String, FutureTask<AppResult<NativeSession>>>()

    internal constructor(
        refresher: TokenRefresher,
        store: SessionTokenStore,
        events: SessionEventBus,
        executor: Executor,
    ) : this(refresher, store, events) {
        this.executor = executor
    }

    private fun newRefreshExecutor(): Executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "iraniyaragh-auth-refresh").apply { isDaemon = true }
    }

    override fun refreshOnce(expectedGeneration: String?): AppResult<NativeSession> {
        val credentials = store.readSession() ?: return sessionFailure()
        if (expectedGeneration != null && credentials.generation != expectedGeneration) return sessionFailure()
        val task = synchronized(lock) {
            flights[credentials.generation] ?: FutureTask(Callable { performRefresh(credentials) }).also { created ->
                flights[credentials.generation] = created
                executor.execute(created)
            }
        }
        return try {
            task.get()
        } catch (error: InterruptedException) {
            Thread.currentThread().interrupt()
            sessionFailure()
        } catch (error: ExecutionException) {
            sessionFailure(error.cause)
        }
    }

    private fun performRefresh(credentials: StoredSession): AppResult<NativeSession> {
        try {
            val current = store.readSession()
            if (current == null || current.generation != credentials.generation ||
                current.userId != credentials.userId
            ) return sessionFailure()

            return when (val result = refresher.refresh(current)) {
                is AppResult.Success -> {
                    if (store.updateSession(credentials.generation, result.data) != null) result else sessionFailure()
                }

                is AppResult.Failure -> {
                    val reason = if (result.error.code == "AUTH_SESSION_REPLAYED") {
                        SessionEventReason.REPLAY_DETECTED
                    } else {
                        SessionEventReason.INVALIDATED
                    }
                    if (store.clearIfCurrent(credentials.generation)) {
                        events.publish(SessionEvent(reason, credentials.generation))
                    }
                    result
                }
            }
        } finally {
            synchronized(lock) { flights.remove(credentials.generation) }
        }
    }

    private fun sessionFailure(cause: Throwable? = null): AppResult.Failure = AppResult.Failure(
        AppError(
            kind = AppErrorKind.UNAUTHORIZED,
            code = "AUTH_SESSION_INVALID",
            cause = cause,
        ),
    )
}

@Singleton
class SessionEventBusImpl @Inject constructor() : SessionEventBus {
    private val _events = MutableSharedFlow<SessionEvent>(extraBufferCapacity = 16)
    override val events: SharedFlow<SessionEvent> = _events.asSharedFlow()

    override fun publish(event: SessionEvent) {
        _events.tryEmit(event)
    }
}

@Singleton
class NativeSessionManager @Inject constructor(
    private val store: SessionTokenStore,
    private val authRepository: ir.iraniyaragh.core.model.AuthRepository,
    events: SessionEventBus,
    dispatchers: ir.iraniyaragh.core.common.AppDispatchers,
) : SessionManager {
    private val _sessionState = MutableStateFlow(store.readSession()?.let {
        SessionIdentity(it.userId, it.generation)
    })
    override val sessionState: StateFlow<SessionIdentity?> = _sessionState.asStateFlow()

    init {
        CoroutineScope(SupervisorJob() + dispatchers.default).launch {
            events.events.collect { event ->
                _sessionState.update { active -> active?.takeUnless { it.generation == event.generation } }
            }
        }
    }

    override fun getInstanceId(): InstanceId = store.getOrCreateInstanceId()

    @Synchronized
    override fun establish(session: NativeSession) {
        val stored = store.establishSession(session)
        _sessionState.value = SessionIdentity(stored.userId, stored.generation)
    }

    override suspend fun signOut() {
        val credentials = synchronized(this) {
            val current = store.readSession()
            forgetCurrentSession()
            current
        }
        // Capture the previous session before waiting on the network.
        // A later sign-in is independent of this logout result.
        if (credentials != null) authRepository.logout(credentials.refreshToken, credentials.instanceId)
    }

    @Synchronized
    override fun forgetCurrentSession() {
        store.clear()
        _sessionState.value = null
    }
}

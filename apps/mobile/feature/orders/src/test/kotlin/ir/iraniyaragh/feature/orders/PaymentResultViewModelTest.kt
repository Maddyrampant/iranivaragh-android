package ir.iraniyaragh.feature.orders

import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.*
import ir.iraniyaragh.core.testing.FakeSessionManager
import ir.iraniyaragh.core.testing.fakePrincipal
import java.math.BigInteger
import java.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PaymentResultViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val sessions = FakeSessionManager()
    private val amount = Money(BigInteger.valueOf(1000L))
    private var local: PaymentInitiation? = PaymentInitiation("payment-1", "PENDING", "ZARINPAL", amount, "fixture-authority", "https://example.com")
    private val response = CompletableDeferred<PaymentOutcome>()
    private var calls = 0
    private val model = PaymentResultViewModel(object : PaymentRepository {
        override suspend fun initiate(orderId: String): AppResult<PaymentInitiation> = error("No real payment is initiated")
        override suspend fun reconcile(operation: IdempotencyOperation): AppResult<Unit> = error("No real reconciliation is initiated")
        override suspend fun lastInitiation(orderId: String): AppResult<PaymentInitiation?> = AppResult.Success(local)
        override suspend fun verify(authority: String, status: String?): AppResult<PaymentOutcome> {
            calls++
            assertEquals("fixture-authority", authority)
            assertNull(status)
            return AppResult.Success(response.await())
        }
    }, sessions)

    @Before fun initMain() = Dispatchers.setMain(dispatcher)
    @After fun resetMain() = Dispatchers.resetMain()

    @Test
    fun paidRequiresMatchingServerProof() = runTest(dispatcher) {
        login("A")
        model.load("order-1")
        runCurrent()
        response.complete(paid("order-1"))
        runCurrent()
        assertTrue(model.state.value.outcome is PaymentOutcome.Paid)
        assertFalse(model.state.value.isLoading)
    }

    @Test
    fun anotherOrderCannotAppearPaid() = runTest(dispatcher) {
        login("A")
        model.load("order-1")
        runCurrent()
        response.complete(paid("order-2"))
        runCurrent()
        assertNull(model.state.value.outcome)
        assertEquals("CONTRACT_VIOLATION", model.state.value.error?.code)
    }

    @Test
    fun lateSuccessCannotReplaceNewCustomerState() = runTest(dispatcher) {
        login("A")
        model.load("order-1")
        runCurrent()
        login("B")
        local = null
        model.load("order-1")
        runCurrent()
        response.complete(paid("order-1"))
        runCurrent()
        assertEquals("B", model.state.value.owner?.userId)
        assertEquals("PAYMENT_NOT_FOUND", model.state.value.error?.code)
        assertNull(model.state.value.outcome)
        assertEquals(1, calls)
    }

    @Test
    fun signedOutReturnNeverVerifiesPayment() = runTest(dispatcher) {
        model.load("order-1")
        runCurrent()
        assertEquals(0, calls)
        assertEquals("AUTH_SESSION_INVALID", model.state.value.error?.code)
    }

    private fun login(id: String) = sessions.establish(NativeSession(
        AccessToken("fixture-access"), RefreshToken("fixture-refresh"),
        Instant.parse("2026-01-03T00:00:00Z"), fakePrincipal().copy(userId = id),
    ))

    private fun paid(order: String) = PaymentOutcome.Paid(PaymentVerification(
        "payment-1", "PAID", "ZARINPAL", amount, "fixture-authority", "ref-1", "VERIFIED", order, "PAID", null, null,
    ))
}

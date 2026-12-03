package ir.iraniyaragh.feature.profile

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.AddressDraft
import ir.iraniyaragh.core.model.CustomerAccount
import ir.iraniyaragh.core.testing.FakeCustomerProfileRepository
import ir.iraniyaragh.core.testing.FakeSessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsAccount() = runTest(dispatcher) {
        val repository = FakeCustomerProfileRepository()
        val viewModel = ProfileViewModel(repository, FakeSessionManager())
        dispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.state.value.account)
        assertNull(viewModel.state.value.error)
        assertEquals(false, viewModel.state.value.isLoading)
    }

    @Test
    fun missingAccountOffersInitializationInsteadOfFakeData() = runTest(dispatcher) {
        val repository = FakeCustomerProfileRepository().apply {
            getResult = AppResult.Failure(AppError(AppErrorKind.NOT_FOUND, code = "NOT_FOUND"))
        }
        val viewModel = ProfileViewModel(repository, FakeSessionManager())
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(true, viewModel.state.value.needsInitialization)
        assertNull(viewModel.state.value.account)
    }

    @Test
    fun updateUsesAccountVersionAndTrimsNames() = runTest(dispatcher) {
        val repository = FakeCustomerProfileRepository()
        val viewModel = ProfileViewModel(repository, FakeSessionManager())
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.updateProfile("  Ali  ", " ")
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, repository.lastExpectedVersion)
        assertEquals(Pair("Ali", null), repository.lastUpdateNames)
        assertEquals(true, viewModel.state.value.saved)
    }

    @Test
    fun replacesAddressesWithDrafts() = runTest(dispatcher) {
        val repository = FakeCustomerProfileRepository()
        val viewModel = ProfileViewModel(repository, FakeSessionManager())
        dispatcher.scheduler.advanceUntilIdle()
        val draft = AddressDraft("home", "Test Receiver", "+989123456789", "07", "Shiraz", "Address line")
        viewModel.replaceAddresses(listOf(draft))
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf(draft), repository.lastAddresses)
        assertEquals(true, viewModel.state.value.saved)
    }

    @Test
    fun signOutClearsSession() = runTest(dispatcher) {
        val sessionManager = FakeSessionManager()
        val repository = FakeCustomerProfileRepository()
        val viewModel = ProfileViewModel(repository, sessionManager)
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.signOut()
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, sessionManager.signOutCount)
        assertEquals(true, viewModel.state.value.signedOut)
        assertNull(viewModel.state.value.account)
    }

    @Test
    fun failureIsNotReportedAsSaved() = runTest(dispatcher) {
        val repository = FakeCustomerProfileRepository().apply {
            updateResult = AppResult.Failure(AppError(AppErrorKind.CONFLICT, code = "STALE_VERSION"))
        }
        val viewModel = ProfileViewModel(repository, FakeSessionManager())
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.updateProfile("Ali", null)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals("STALE_VERSION", viewModel.state.value.error?.code)
        assertEquals(false, viewModel.state.value.saved)
    }

    private fun account(): CustomerAccount = CustomerAccount("fixture-id", "+989123456789", null, null, 1, emptyList())
}

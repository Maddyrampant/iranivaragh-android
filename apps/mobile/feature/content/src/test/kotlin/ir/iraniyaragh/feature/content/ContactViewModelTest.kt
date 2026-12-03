package ir.iraniyaragh.feature.content

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.ContactLink
import ir.iraniyaragh.core.model.SupportConfig
import ir.iraniyaragh.core.model.SupportRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ContactViewModelTest {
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
    fun loadsSupportConfig() = runTest(dispatcher) {
        val config = SupportConfig(
            links = listOf(ContactLink("phone", "phone", "تلفن", "02100000000")),
            helperEnabled = true,
            returnsEnabled = false,
        )
        val viewModel = ContactViewModel(FakeSupportRepository(AppResult.Success(config)))
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(config, viewModel.state.value.config)
        assertEquals(false, viewModel.state.value.isLoading)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun surfacesFailure() = runTest(dispatcher) {
        val viewModel = ContactViewModel(
            FakeSupportRepository(AppResult.Failure(AppError(AppErrorKind.OFFLINE))),
        )
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(AppErrorKind.OFFLINE, viewModel.state.value.error?.kind)
        assertNull(viewModel.state.value.config)
    }

    private class FakeSupportRepository(
        private val result: AppResult<SupportConfig>,
    ) : SupportRepository {
        override suspend fun config(): AppResult<SupportConfig> = result
    }
}

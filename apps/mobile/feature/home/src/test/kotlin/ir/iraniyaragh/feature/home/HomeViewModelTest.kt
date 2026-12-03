package ir.iraniyaragh.feature.home

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.HomeContent
import ir.iraniyaragh.core.testing.FakeCatalogRepository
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
class HomeViewModelTest {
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
    fun loadsHomeContent() = runTest(dispatcher) {
        val repository = FakeCatalogRepository()
        repository.homeResult = AppResult.Success(
            HomeContent(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList()),
        )
        val viewModel = HomeViewModel(repository)
        dispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.state.value.content)
        assertEquals(false, viewModel.state.value.isLoading)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun surfacesFailureInsteadOfFakeSuccess() = runTest(dispatcher) {
        val repository = FakeCatalogRepository()
        repository.homeResult = AppResult.Failure(AppError(AppErrorKind.OFFLINE))
        val viewModel = HomeViewModel(repository)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(AppErrorKind.OFFLINE, viewModel.state.value.error?.kind)
        assertNull(viewModel.state.value.content)
    }

    @Test
    fun keepsContentWhenRefreshFails() = runTest(dispatcher) {
        val repository = FakeCatalogRepository()
        val content = HomeContent(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        repository.homeResult = AppResult.Success(content)
        val viewModel = HomeViewModel(repository)
        dispatcher.scheduler.advanceUntilIdle()
        repository.homeResult = AppResult.Failure(AppError(AppErrorKind.OFFLINE))
        viewModel.load()
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(content, viewModel.state.value.content)
        assertEquals(AppErrorKind.OFFLINE, viewModel.state.value.error?.kind)
    }

    @Test
    fun exposesPartialFailureWithContent() = runTest(dispatcher) {
        val repository = FakeCatalogRepository()
        val content = HomeContent(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        repository.homeResult = AppResult.Success(
            content,
            partialFailure = AppError(AppErrorKind.TIMEOUT),
        )
        val viewModel = HomeViewModel(repository)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(content, viewModel.state.value.content)
        assertEquals(AppErrorKind.TIMEOUT, viewModel.state.value.error?.kind)
    }
}

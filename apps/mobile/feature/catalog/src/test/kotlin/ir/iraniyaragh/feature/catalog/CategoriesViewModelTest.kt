package ir.iraniyaragh.feature.catalog

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.Brand
import ir.iraniyaragh.core.model.Category
import ir.iraniyaragh.core.testing.FakeCatalogRepository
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
class CategoriesViewModelTest {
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
    fun loadsCategoriesAndBrands() = runTest(dispatcher) {
        val repository = FakeCatalogRepository()
        val category = category("cat-1", "ابزار برقی")
        val brand = Brand("brand-1", "بوش", "bosch", image = null)
        repository.categoriesResult = AppResult.Success(listOf(category))
        repository.brandsResult = AppResult.Success(listOf(brand))
        val viewModel = CategoriesViewModel(repository)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf(category), viewModel.state.value.categories)
        assertEquals(listOf(brand), viewModel.state.value.brands)
        assertEquals(false, viewModel.state.value.isLoading)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun surfacesErrorWhenBothRequestsFail() = runTest(dispatcher) {
        val repository = FakeCatalogRepository()
        repository.categoriesResult = AppResult.Failure(AppError(AppErrorKind.OFFLINE))
        repository.brandsResult = AppResult.Failure(AppError(AppErrorKind.OFFLINE))
        val viewModel = CategoriesViewModel(repository)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(AppErrorKind.OFFLINE, viewModel.state.value.error?.kind)
        assertEquals(emptyList<Category>(), viewModel.state.value.categories)
    }

    @Test
    fun keepsCategoriesWhenBrandsFail() = runTest(dispatcher) {
        val repository = FakeCatalogRepository()
        val category = category("cat-1", "ابزار برقی")
        repository.categoriesResult = AppResult.Success(listOf(category))
        repository.brandsResult = AppResult.Failure(AppError(AppErrorKind.TIMEOUT))
        val viewModel = CategoriesViewModel(repository)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf(category), viewModel.state.value.categories)
        assertEquals(AppErrorKind.TIMEOUT, viewModel.state.value.partialFailure?.kind)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun filtersByChildNameAndNormalizesArabicLetters() {
        val child = category("cat-2", "پیچ‌گوشتی شارژی")
        val root = category("cat-1", "ابزار برقی", children = listOf(child))
        val other = category("cat-3", "رنگ و چسب")

        assertEquals(listOf(root), filterCategories(listOf(root, other), "پيچ گوشتي"))
        assertEquals(listOf(other), filterCategories(listOf(root, other), "چسب"))
        assertEquals(listOf(root, other), filterCategories(listOf(root, other), "  "))
    }

    private fun category(
        id: String,
        name: String,
        children: List<Category> = emptyList(),
    ) = Category(
        id = id,
        name = name,
        slug = id,
        parentId = null,
        children = children,
        image = null,
    )
}

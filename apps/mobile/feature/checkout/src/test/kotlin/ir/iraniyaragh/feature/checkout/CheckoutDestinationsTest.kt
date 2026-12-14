package ir.iraniyaragh.feature.checkout

import ir.iraniyaragh.core.common.AppError
import ir.iraniyaragh.core.common.AppErrorKind
import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.CheckoutAddress
import ir.iraniyaragh.core.model.CheckoutOutcome
import ir.iraniyaragh.core.model.CheckoutPreview
import ir.iraniyaragh.core.model.CheckoutRepository
import ir.iraniyaragh.core.model.DeliveryCity
import ir.iraniyaragh.core.model.DeliveryDestination
import ir.iraniyaragh.core.model.DeliveryGeography
import ir.iraniyaragh.core.model.DeliveryProvince
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CheckoutDestinationsTest {
    @Test
    fun `only verified city from selected province reaches checkout preview`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = FixtureRepository()
            val model = CheckoutViewModel(repository)
            advanceUntilIdle()
            model.selectProvince("teh")
            model.selectCity("karaj")
            model.preview()
            advanceUntilIdle()
            assertNull(repository.sent)
            model.selectCity("tehran")
            model.preview()
            advanceUntilIdle()
            assertEquals("TEH", repository.sent?.provinceCode)
            assertEquals("تهران", repository.sent?.city)
            assertEquals(DeliveryDestination(7, "teh", "tehran"), repository.sent?.destination)
            model.selectProvince("alborz")
            assertNull(model.state.value.cityId)
            assertNull(model.state.value.selectedQuoteId)
            assertNull(model.state.value.destination)
        } finally {
            Dispatchers.resetMain()
        }
    }

    private class FixtureRepository : CheckoutRepository {
        var sent: CheckoutAddress? = null
        override suspend fun destinations(): AppResult<DeliveryGeography> = AppResult.Success(
            DeliveryGeography(7, listOf(
                DeliveryProvince("teh", "TEH", "تهران", listOf(DeliveryCity("tehran", "تهران", null))),
                DeliveryProvince("alborz", "ABZ", "البرز", listOf(DeliveryCity("karaj", "کرج", null))),
            )),
        )

        override suspend fun preview(address: CheckoutAddress): AppResult<CheckoutPreview> {
            sent = address
            return AppResult.Failure(AppError(AppErrorKind.VALIDATION))
        }

        override suspend fun create(address: CheckoutAddress, shippingQuoteId: String): AppResult<CheckoutOutcome> =
            error("Not exercised by this test")
    }
}

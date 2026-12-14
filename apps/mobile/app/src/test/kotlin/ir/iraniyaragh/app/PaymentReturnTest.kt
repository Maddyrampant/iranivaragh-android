package ir.iraniyaragh.app

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PaymentReturnTest {
    @Test
    fun canonicalReturnIsAcceptedForBothWebsiteHosts() {
        assertEquals("cmtest-123", PaymentReturnLink.parse("https://iraniyaragh.com/payment/cmtest-123/result"))
        assertEquals("cmtest-123", PaymentReturnLink.parse("https://www.iraniyaragh.com/payment/cmtest-123/result"))
        assertNull(PaymentReturnLink.parse("https://iraniyaragh.com/payment/cmtest-123"))
        assertNull(PaymentReturnLink.parse("https://iraniyaragh.com/payment/cmtest-123/result?status=OK"))
        assertNull(PaymentReturnLink.parse("https://example.com/payment/cmtest-123/result"))
    }

    @Test
    fun coldLaunchKeepsReturnUntilNavigationStartsAndConsumesItOnce() = runTest {
        val inbox = PaymentReturnInbox()
        inbox.accept("https://iraniyaragh.com/payment/first-order/result")
        assertEquals("first-order", inbox.returns.first())
        inbox.accept("https://iraniyaragh.com/payment/next-order/result")
        assertEquals("next-order", inbox.returns.first())
    }
}

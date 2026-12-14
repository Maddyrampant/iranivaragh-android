package ir.iraniyaragh.core.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ShippingThresholdTest {
    @Test fun distinguishesStrictThresholdFromInclusiveFloorAndPreservesFraction() {
        assertEquals(ShippingThreshold(true, 200_000_000.toBigInteger()), shippingThreshold(200_000_001.toBigInteger()))
        assertEquals(ShippingThreshold(false, 200_000_000.toBigInteger()), shippingThreshold(200_000_000.toBigInteger()))
        assertEquals(ShippingThreshold(false, 123_456.toBigInteger()), shippingThreshold(123_456.toBigInteger()))
        assertEquals(ShippingThreshold(false, 1.toBigInteger()), shippingThreshold(1.toBigInteger()))
    }
}

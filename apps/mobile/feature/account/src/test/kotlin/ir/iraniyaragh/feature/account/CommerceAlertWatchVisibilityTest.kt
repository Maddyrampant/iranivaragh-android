package ir.iraniyaragh.feature.account

import ir.iraniyaragh.core.model.CommerceAlertAvailability
import ir.iraniyaragh.core.model.CommerceAlertPreferences
import ir.iraniyaragh.core.model.CommerceWatch
import ir.iraniyaragh.core.model.CommerceWatchKind
import org.junit.Assert.*
import org.junit.Test

class CommerceAlertWatchVisibilityTest {
    @Test fun onlyOutOfStockOffersANewStockWatchAndUseExactVariant() {
        val enabled = CommerceAlertPreferences(CommerceAlertAvailability(true, true, false), false, emptySet())
        assertEquals(listOf(CommerceWatchKind.PRICE), visibleWatchKinds(enabled, "v1", false))
        assertEquals(listOf(CommerceWatchKind.STOCK, CommerceWatchKind.PRICE), visibleWatchKinds(enabled, "v1", true))
    }

    @Test fun alreadyWatchedStillOffersRemovalWhenStoreTemporarilyDisablesIt() {
        val disabled = CommerceAlertPreferences(
            CommerceAlertAvailability(false, false, false), false, setOf(CommerceWatch("v1", CommerceWatchKind.STOCK)),
        )
        assertEquals(listOf(CommerceWatchKind.STOCK), visibleWatchKinds(disabled, "v1", false))
        assertEquals(emptyList<CommerceWatchKind>(), visibleWatchKinds(disabled, "v2", true))
    }
}

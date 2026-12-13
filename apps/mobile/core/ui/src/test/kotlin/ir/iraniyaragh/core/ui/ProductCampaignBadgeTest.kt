package ir.iraniyaragh.core.ui

import ir.iraniyaragh.core.model.ProductCampaignScope
import ir.iraniyaragh.core.model.PublicProductCampaign
import org.junit.Assert.*
import org.junit.Test

class ProductCampaignBadgeTest {
    @Test fun matchesSitePriorityActiveThenTieredThenUpcomingAndHonorsServerExclusions() {
        val soon = campaign("Upcoming", scheduled = true)
        val tiered = campaign("Tier", tiered = true)
        val excluded = campaign("Excluded", scope = ProductCampaignScope.AllExcept(setOf("p-1")))
        val live = campaign("Live", scope = ProductCampaignScope.Selected(setOf("p-1")))
        assertEquals(live, productCampaignBadge("p-1", listOf(soon, tiered, excluded, live)))
        assertEquals(tiered, productCampaignBadge("p-1", listOf(soon, excluded, tiered)))
        assertEquals(soon, productCampaignBadge("p-1", listOf(excluded, soon)))
        assertNull(productCampaignBadge("p-1", listOf(excluded)))
        assertNull(productCampaignBadge("", listOf(soon)))
    }

    private fun campaign(
        label: String,
        scheduled: Boolean = false,
        tiered: Boolean = false,
        scope: ProductCampaignScope = ProductCampaignScope.AllExcept(emptySet()),
    ) = PublicProductCampaign(scope, label, scheduled, tiered, null, null)
}

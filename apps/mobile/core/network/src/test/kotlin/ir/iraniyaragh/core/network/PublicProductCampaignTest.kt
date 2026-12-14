package ir.iraniyaragh.core.network

import ir.iraniyaragh.core.model.ProductCampaignScope
import java.time.Instant
import org.junit.Assert.*
import org.junit.Test

class PublicProductCampaignTest {
    private val source = PublicCampaignItemDto(
        kind = "PERCENTAGE", scheduled = false,
        startsAt = "2026-12-13T23:00:00Z", endsAt = "2026-12-14T01:00:00Z",
        scope = PublicCampaignScopeDto(false, productIds = listOf("p-2", "p-5")),
        name = "عنوان عمومی", badgeText = "جشنواره یراق",
    )

    @Test fun trustsOnlyExactProductIdsAndServerText() {
        val targeted = requireNotNull(source.toPublicProductOrNull())
        assertEquals(ProductCampaignScope.Selected(setOf("p-2", "p-5")), targeted.scope)
        assertTrue(targeted.scope.contains("p-5"))
        assertFalse(targeted.scope.contains("p-6"))
        assertEquals("جشنواره یراق", targeted.label)
        val global = requireNotNull(source.copy(scope = PublicCampaignScopeDto(true, exceptProductIds = listOf("p-5")), badgeText = null).toPublicProductOrNull())
        assertEquals("عنوان عمومی", global.label)
        assertFalse(global.scope.contains("p-5"))
        assertTrue(global.scope.contains("p-6"))
    }

    @Test fun upcomingBadgesAreNeverActivatedWithoutAServerRefresh() {
        val upcoming = requireNotNull(source.copy(scheduled = true).toPublicProductOrNull())
        val live = requireNotNull(source.toPublicProductOrNull())
        val start = Instant.parse("2026-12-13T23:00:00Z")
        val end = Instant.parse("2026-12-14T01:00:00Z")
        assertTrue(upcoming.isVisibleAt(start.minusNanos(1)))
        assertFalse(upcoming.isVisibleAt(start))
        assertFalse(live.isVisibleAt(start.minusNanos(1)))
        assertTrue(live.isVisibleAt(start))
        assertFalse(live.isVisibleAt(end))
    }

    @Test fun rejectsUnknownSchemeOrMissingOrConflictingScopeAndTime() {
        listOf(
            source.copy(kind = "PRIVATE_COUPON"),
            source.copy(kind = "FREE_SHIPPING"),
            source.copy(scope = PublicCampaignScopeDto(true)),
            source.copy(scope = PublicCampaignScopeDto(false, productIds = emptyList())),
            source.copy(scope = PublicCampaignScopeDto(false, exceptProductIds = listOf("p-7"), productIds = listOf("p-2"))),
            source.copy(scope = PublicCampaignScopeDto(true, exceptProductIds = emptyList(), productIds = listOf("p-2"))),
            source.copy(scheduled = true, startsAt = null),
            source.copy(badgeText = " "),
            source.copy(endsAt = "non-date"),
        ).forEach { assertNull(it.toPublicProductOrNull()) }
    }
}

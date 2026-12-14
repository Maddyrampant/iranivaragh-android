package ir.iraniyaragh.core.testing

import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.SessionIdentity
import ir.iraniyaragh.core.model.WishlistItem
import ir.iraniyaragh.core.model.WishlistRepository

class FakeWishlistRepository : WishlistRepository {
    var getResult: AppResult<List<WishlistItem>> = AppResult.Success(emptyList())
    var setResult: AppResult<List<WishlistItem>> = getResult
    var mergeResult: AppResult<List<WishlistItem>> = getResult
    var lastSet: Pair<String, Boolean>? = null
    var lastMerge: List<String> = emptyList()
    var getCalls = 0
    var mergeCalls = 0

    override suspend fun get(owner: SessionIdentity): AppResult<List<WishlistItem>> {
        getCalls += 1
        return getResult
    }

    override suspend fun set(owner: SessionIdentity, slug: String, enabled: Boolean, idempotencyKey: String): AppResult<List<WishlistItem>> {
        lastSet = slug to enabled
        return setResult
    }

    override suspend fun merge(owner: SessionIdentity, slugs: List<String>, idempotencyKey: String): AppResult<List<WishlistItem>> {
        lastMerge = slugs
        mergeCalls += 1
        return mergeResult
    }
}

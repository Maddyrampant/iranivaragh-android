package ir.iraniyaragh.feature.account

import ir.iraniyaragh.core.common.AppResult
import ir.iraniyaragh.core.model.AccessToken
import ir.iraniyaragh.core.model.NativeSession
import ir.iraniyaragh.core.model.NotificationItem
import ir.iraniyaragh.core.model.NotificationPage
import ir.iraniyaragh.core.model.NotificationRepository
import ir.iraniyaragh.core.model.RefreshToken
import ir.iraniyaragh.core.testing.FakeSessionManager
import ir.iraniyaragh.core.testing.fakePrincipal
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsInboxTest {
    private val dispatcher = StandardTestDispatcher()
    private val sessions = FakeSessionManager()
    private val notifications = FakeNotifications()

    @Before fun initMain() = Dispatchers.setMain(dispatcher)
    @After fun resetMain() = Dispatchers.resetMain()

    @Test fun doesNotLoadAsGuestAndClearsPriorAccountOnSignOut() = runTest(dispatcher) {
        val vm = NotificationsViewModel(notifications, sessions)
        advanceUntilIdle()
        assertTrue(notifications.calls.isEmpty())
        assertNull(vm.state.value.page)
        sessions.establish(NativeSession(AccessToken("test-access-token"), RefreshToken("test-refresh-token"),
            Instant.parse("2026-12-15T00:00:00Z"), fakePrincipal()))
        advanceUntilIdle()
        assertEquals(listOf<String?>(null), notifications.calls)
        assertEquals("new-a", vm.state.value.page?.items?.first()?.id)
        sessions.signOut()
        advanceUntilIdle()
        assertNull(vm.state.value.identity)
        assertNull(vm.state.value.page)
        assertEquals(0, vm.state.value.unreadCount)
    }

    @Test fun loadsOlderPagesWithoutDuplicatesAndKeepsServerReportedReadCount() = runTest(dispatcher) {
        val vm = NotificationsViewModel(notifications, sessions)
        sessions.establish(NativeSession(AccessToken("test-access-token"), RefreshToken("test-refresh-token"),
            Instant.parse("2026-12-15T00:00:00Z"), fakePrincipal()))
        advanceUntilIdle()
        vm.loadMore()
        vm.loadMore()
        advanceUntilIdle()
        assertEquals(listOf(null, "older"), notifications.calls)
        assertEquals(listOf("new-a", "new-b", "old"), vm.state.value.page?.items?.map { it.id })
        assertNull(vm.state.value.page?.nextCursor)
        vm.setRead("old", true)
        advanceUntilIdle()
        assertEquals(4, vm.state.value.unreadCount)
        assertTrue(vm.state.value.page?.items?.last()?.read == true)
        assertEquals(3, vm.state.value.page?.items?.size)
    }

    @Test fun repeatedCursorOrNoNewRowsStopsDuplicatePagination() {
        val existing = NotificationPage(listOf(item("a")), 3, "more")
        val duplicate = NotificationPage(listOf(item("a").copy(read = true)), 2, "more-next")
        val merged = mergeNotificationPage(existing, duplicate, "more")
        assertNull(merged.nextCursor)
        assertTrue(merged.items.single().read)
        assertEquals(2, merged.unreadCount)
    }

    private class FakeNotifications : NotificationRepository {
        val calls = mutableListOf<String?>()
        override suspend fun list(cursor: String?, unreadOnly: Boolean): AppResult<NotificationPage> {
            calls.add(cursor)
            return AppResult.Success(if (cursor == null) NotificationPage(listOf(item("new-a"), item("new-b")), 6, "older")
                else NotificationPage(listOf(item("new-b"), item("old")), 5, "older"))
        }
        override suspend fun unreadCount() = AppResult.Success(4)
        override suspend fun markAllRead() = AppResult.Success(0)
        override suspend fun setRead(id: String, read: Boolean) = AppResult.Success(item(id).copy(read = read))
    }

    private companion object {
        fun item(id: String) = NotificationItem(id, "ORDER_CREATED", "fixture", "fixture", "/orders/order-1", false, "2026-12-14T01:00Z")
    }
}

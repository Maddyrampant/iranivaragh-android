package ir.iraniyaragh.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePreferenceTest {
    @Test
    fun `explicit light dark and system choices survive persisted representation`() {
        assertEquals(ThemePreference.SYSTEM, ThemePreference.fromStored(-1))
        assertFalse(ThemePreference.fromStored(0).isDark(false))
        assertTrue(ThemePreference.fromStored(0).isDark(true))
        assertFalse(ThemePreference.fromStored(1).isDark(true))
        assertTrue(ThemePreference.fromStored(2).isDark(false))
        ThemePreference.entries.forEach { assertEquals(it, ThemePreference.fromStored(it.stored)) }
    }
}

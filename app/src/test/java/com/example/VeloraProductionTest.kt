package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.auth.isValidEmailFormat
import com.example.auth.passwordStrengthScore
import com.example.data.AccountStatus
import com.example.data.AdminAction
import com.example.data.GameType
import com.example.data.PlatformSettings
import com.example.data.RoundOutcome
import com.example.data.TicketStatus
import com.example.data.defaultGameConfigs
import com.example.util.VeloraTelemetry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VeloraProductionTest {

    @Test
    fun `brand metadata and nav labels match Phase 7 requirements`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("VELORA", context.getString(R.string.app_name))
        assertEquals("Home", context.getString(R.string.nav_lounge))
        assertEquals("Games", context.getString(R.string.nav_games))
        assertEquals("Activity", context.getString(R.string.nav_history))
        assertEquals("Profile", context.getString(R.string.nav_profile))
        assertTrue(context.getString(R.string.free_play_badge).contains("NO REAL MONEY"))
    }

    @Test
    fun `default game catalog contains all 6 games with valid Firestore slugs`() {
        val slugRegex = Regex("^[A-Z0-9_]{2,24}$")
        val games = defaultGameConfigs()
        assertEquals(6, games.size)
        val ids = games.map { it.gameId }.toSet()
        assertTrue(ids.containsAll(GameType.entries.map { it.name }))
        games.forEach { cfg ->
            assertTrue("Invalid slug ${cfg.gameId}", slugRegex.matches(cfg.gameId))
            assertTrue("Title blank for ${cfg.gameId}", cfg.title.isNotBlank())
            assertTrue("maxPlay out of bounds for ${cfg.gameId}", cfg.maxPlay in 10L..100_000L)
            assertTrue("sortOrder out of bounds for ${cfg.gameId}", cfg.sortOrder in 0L..100L)
        }
    }

    @Test
    fun `email validation and password strength scoring behave strictly`() {
        assertTrue(isValidEmailFormat("player@velora.app"))
        assertFalse(isValidEmailFormat("invalid-email"))
        assertFalse(isValidEmailFormat(""))
        assertEquals(0, passwordStrengthScore("abc"))
        assertEquals(1, passwordStrengthScore("abcdefgh"))
        assertEquals(2, passwordStrengthScore("Abcdefgh"))
        assertEquals(3, passwordStrengthScore("Abcdefg1"))
        assertEquals(4, passwordStrengthScore("Abcdefg1!"))
    }

    @Test
    fun `enum deserialization falls back safely on unknown backend values`() {
        assertEquals(GameType.DICE, GameType.fromRaw("UNKNOWN_GAME"))
        assertEquals(RoundOutcome.LOSS, RoundOutcome.fromRaw("INVALID"))
        assertEquals(AccountStatus.ACTIVE, AccountStatus.fromRaw(null))
        assertEquals(TicketStatus.OPEN, TicketStatus.fromRaw("PENDING"))
        assertEquals(AdminAction.GAME_CREATED, AdminAction.fromRaw("GAME_CREATED"))
        assertEquals(AdminAction.MAINTENANCE_TOGGLED, AdminAction.fromRaw("MAINTENANCE_TOGGLED"))
    }

    @Test
    fun `default platform settings keep maintenance mode disabled`() {
        val settings = PlatformSettings()
        assertEquals("VELORA", settings.siteTitle)
        assertFalse(settings.maintenanceMode)
        assertFalse(settings.announcementEnabled)
    }

    @Test
    fun `telemetry records screen views and game launches without PII`() {
        val beforeViews = VeloraTelemetry.metrics.value.totalScreenViews
        VeloraTelemetry.recordScreenView("Home")
        VeloraTelemetry.recordGameLaunch("MINES")
        val after = VeloraTelemetry.metrics.value
        assertEquals(beforeViews + 1, after.totalScreenViews)
        assertTrue((after.gameLaunchesByType["MINES"] ?: 0) >= 1)
    }
}

package com.example.util

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Privacy-conscious, in-memory engagement & performance telemetry.
 * Stores aggregate counters only — zero PII, zero cookies, zero third-party SDK tracking.
 */
data class SessionMetrics(
    val startupDurationMs: Long = 0L,
    val totalScreenViews: Int = 0,
    val screenViewsByName: Map<String, Int> = emptyMap(),
    val gameLaunchesByType: Map<String, Int> = emptyMap()
)

object VeloraTelemetry {
    private var launchStartElapsedMs: Long = 0L
    private var startupRecorded = false

    private val _metrics = MutableStateFlow(SessionMetrics())
    val metrics: StateFlow<SessionMetrics> = _metrics.asStateFlow()

    fun markAppLaunch() {
        launchStartElapsedMs = SystemClock.elapsedRealtime()
        startupRecorded = false
    }

    fun markFirstInteractive() {
        if (!startupRecorded && launchStartElapsedMs > 0L) {
            startupRecorded = true
            val duration = (SystemClock.elapsedRealtime() - launchStartElapsedMs).coerceAtLeast(0L)
            _metrics.update { it.copy(startupDurationMs = duration) }
        }
    }

    fun recordScreenView(screenName: String) {
        val clean = screenName.trim().take(32).ifBlank { "unknown" }
        _metrics.update { state ->
            val updated = state.screenViewsByName.toMutableMap()
            updated[clean] = (updated[clean] ?: 0) + 1
            state.copy(
                totalScreenViews = state.totalScreenViews + 1,
                screenViewsByName = updated
            )
        }
    }

    fun recordGameLaunch(gameId: String) {
        val clean = gameId.trim().uppercase().take(24).ifBlank { "UNKNOWN" }
        _metrics.update { state ->
            val updated = state.gameLaunchesByType.toMutableMap()
            updated[clean] = (updated[clean] ?: 0) + 1
            state.copy(gameLaunchesByType = updated)
        }
    }
}

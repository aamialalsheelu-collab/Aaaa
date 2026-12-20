package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class GameType(val label: String, val category: String) {
    DICE("Pulse Dice", "Originals"),
    CRASH("Nova Crash", "Originals"),
    SLOTS("Amethyst Slots", "Slots"),
    BLACKJACK("Royal 21", "Table"),
    ROULETTE("Apex Roulette", "Table"),
    MINES("Nebula Mines", "Originals");

    companion object {
        fun fromRaw(raw: String?): GameType =
            entries.firstOrNull { it.name == raw } ?: DICE
    }
}

enum class RoundOutcome {
    WIN, LOSS, PUSH;

    companion object {
        fun fromRaw(raw: String?): RoundOutcome =
            entries.firstOrNull { it.name == raw } ?: LOSS
    }
}

enum class AccountStatus {
    ACTIVE, SUSPENDED;

    companion object {
        fun fromRaw(raw: String?): AccountStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class ActivityEventType(val label: String) {
    SIGN_IN("Sign In"),
    PROFILE_UPDATED("Profile"),
    DAILY_REFILL("Refill"),
    GAME_ROUND("Gameplay"),
    SUPPORT_TICKET("Support"),
    ADMIN_ACTION("Account");

    companion object {
        fun fromRaw(raw: String?): ActivityEventType =
            entries.firstOrNull { it.name == raw } ?: GAME_ROUND
    }
}

enum class AdminAction(val label: String) {
    USER_SUSPENDED("User Suspended"),
    USER_ACTIVATED("User Activated"),
    TOKENS_GRANTED("Tokens Granted"),
    TOKENS_RESET("Tokens Reset"),
    GAME_UPDATED("Game Updated"),
    GAME_CREATED("Game Created"),
    GAMES_SYNCED("Catalog Synced"),
    TICKET_RESOLVED("Ticket Resolved"),
    SETTINGS_UPDATED("Settings Updated"),
    ANNOUNCEMENT_UPDATED("Announcement Updated"),
    MAINTENANCE_TOGGLED("Maintenance Toggled");

    companion object {
        fun fromRaw(raw: String?): AdminAction =
            entries.firstOrNull { it.name == raw } ?: GAME_UPDATED
    }
}

enum class TicketCategory(val label: String) {
    ACCOUNT("Account"),
    GAMEPLAY("Gameplay"),
    BUG("Bug Report"),
    FEEDBACK("Feedback");

    companion object {
        fun fromRaw(raw: String?): TicketCategory =
            entries.firstOrNull { it.name == raw } ?: GAMEPLAY
    }
}

enum class TicketStatus {
    OPEN, RESOLVED;

    companion object {
        fun fromRaw(raw: String?): TicketStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Player",
    val email: String = "",
    val photoUrl: String = "",
    val authProvider: String = "google.com",
    val tokens: Long = 10_000L,
    val totalRounds: Long = 0L,
    val totalWins: Long = 0L,
    val bestMultiplier: Double = 0.0,
    val status: String = AccountStatus.ACTIVE.name,
    val lastDailyClaimAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AccountActivity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val eventType: String = ActivityEventType.GAME_ROUND.name,
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Player",
    val photoUrl: String = "",
    val tokens: Long = 0L,
    val totalWins: Long = 0L,
    val totalRounds: Long = 0L,
    val bestMultiplier: Double = 0.0,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameRound(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gameType: String = GameType.DICE.name,
    val playAmount: Long = 0L,
    val multiplier: Double = 0.0,
    val payout: Long = 0L,
    val netDelta: Long = 0L,
    val outcome: String = RoundOutcome.LOSS.name,
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameConfig(
    @DocumentId val id: String = "",
    val gameId: String = GameType.DICE.name,
    val title: String = "",
    val category: String = "Originals",
    val tagline: String = "",
    val thumbnailUrl: String = "",
    val enabled: Boolean = true,
    val maxPlay: Long = 5_000L,
    val badge: String = "",
    val sortOrder: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformSettings(
    @DocumentId val id: String = "global",
    val siteTitle: String = "VELORA",
    val announcement: String = "",
    val announcementEnabled: Boolean = false,
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "Scheduled upgrade in progress. Please check back shortly.",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminLog(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val adminEmail: String = "",
    val action: String = AdminAction.GAME_UPDATED.name,
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "",
    val category: String = TicketCategory.GAMEPLAY.name,
    val message: String = "",
    val status: String = TicketStatus.OPEN.name,
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun defaultGameConfigs(): List<GameConfig> = listOf(
    GameConfig(
        id = GameType.DICE.name,
        gameId = GameType.DICE.name,
        title = "Pulse Dice",
        category = "Originals",
        tagline = "Tune target odds with neon precision.",
        enabled = true,
        maxPlay = 5_000L,
        badge = "HOT",
        sortOrder = 0L
    ),
    GameConfig(
        id = GameType.CRASH.name,
        gameId = GameType.CRASH.name,
        title = "Nova Crash",
        category = "Originals",
        tagline = "Ride the curve & eject before implosion.",
        enabled = true,
        maxPlay = 5_000L,
        badge = "LIVE",
        sortOrder = 1L
    ),
    GameConfig(
        id = GameType.SLOTS.name,
        gameId = GameType.SLOTS.name,
        title = "Amethyst Slots",
        category = "Slots",
        tagline = "Triple neon reels & royal crowns.",
        enabled = true,
        maxPlay = 2_500L,
        badge = "NEW",
        sortOrder = 2L
    ),
    GameConfig(
        id = GameType.BLACKJACK.name,
        gameId = GameType.BLACKJACK.name,
        title = "Royal 21",
        category = "Table",
        tagline = "Beat the dealer with pure strategy.",
        enabled = true,
        maxPlay = 5_000L,
        badge = "VIP",
        sortOrder = 3L
    ),
    GameConfig(
        id = GameType.ROULETTE.name,
        gameId = GameType.ROULETTE.name,
        title = "Apex Roulette",
        category = "Table",
        tagline = "Single-zero wheel with sleek odds.",
        enabled = true,
        maxPlay = 5_000L,
        badge = "CLASSIC",
        sortOrder = 4L
    ),
    GameConfig(
        id = GameType.MINES.name,
        gameId = GameType.MINES.name,
        title = "Nebula Mines",
        category = "Originals",
        tagline = "Uncover amethyst gems & dodge plasma mines.",
        enabled = true,
        maxPlay = 5_000L,
        badge = "NEW",
        sortOrder = 5L
    )
)

@Keep
@IgnoreExtraProperties
data class RemoteUserPreferences(
    @DocumentId val id: String = "",
    val userId: String = "",
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val animationsEnabled: Boolean = true,
    val deepObsidianTheme: Boolean = true,
    val defaultPlayAmount: Long = 100L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AppNotification(
    val id: String,
    val title: String,
    val message: String,
    val isAlert: Boolean = false
)

const val STARTING_TOKENS = 10_000L
const val DAILY_REFILL_TOKENS = 2_500L
const val DAILY_REFILL_COOLDOWN_MS = 24L * 60L * 60L * 1000L
const val ADMIN_EMAIL_ALLOWLIST = "aamialalsheelu@gmail.com"

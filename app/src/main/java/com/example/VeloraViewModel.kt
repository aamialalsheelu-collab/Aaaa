package com.example

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountActivity
import com.example.data.AccountStatus
import com.example.data.ActivityEventType
import com.example.data.AdminLog
import com.example.data.AppNotification
import com.example.data.DAILY_REFILL_COOLDOWN_MS
import com.example.data.GameConfig
import com.example.data.GameRound
import com.example.data.GameType
import com.example.data.LeaderboardEntry
import com.example.data.PlatformSettings
import com.example.data.RoundOutcome
import com.example.data.SettingsPreferences
import com.example.data.SupportTicket
import com.example.data.TicketCategory
import com.example.data.TicketStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserSettings
import com.example.data.VeloraRepository
import com.example.data.defaultGameConfigs
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class VeloraViewModel(
    private val repository: VeloraRepository,
    private val settingsPrefs: SettingsPreferences,
    private val currentUserId: String
) : ViewModel() {

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents = _toastEvents.asSharedFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _isEmailVerified = MutableStateFlow(Firebase.auth.currentUser?.isEmailVerified == true)
    val isEmailVerified: StateFlow<Boolean> = _isEmailVerified.asStateFlow()

    val hasPasswordProvider: Boolean
        get() = repository.hasPasswordProvider()

    val authCreatedAtMs: Long?
        get() = Firebase.auth.currentUser?.metadata?.creationTimestamp

    private val _bootstrapping = MutableStateFlow(true)
    val bootstrapping: StateFlow<Boolean> = _bootstrapping.asStateFlow()

    init {
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            if (user != null && user.uid == currentUserId) {
                repository.ensureUserProfile(user).onFailure { err ->
                    _toastEvents.tryEmit(err.localizedMessage ?: "Failed to initialize profile")
                }
                _isEmailVerified.value = user.isEmailVerified
                _isAdmin.value = repository.checkIsAdmin(currentUserId)
            }
            _bootstrapping.value = false
        }
        viewModelScope.launch {
            repository.observeUserPreferences(currentUserId)
                .catch { error ->
                    handleFlowError("preferences", error) { }
                }
                .collect { remote ->
                    if (remote != null) {
                        settingsPrefs.applyRemote(remote)
                    }
                }
        }
    }

    val settings: StateFlow<UserSettings> = settingsPrefs.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UserSettings())

    val profileState: StateFlow<UiState<UserProfile>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            if (profile != null) UiState.Success(profile)
            else UiState.Loading
        }
        .catch { error ->
            handleFlowError("profile", error) { emit(UiState.Error(it)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val accountActivity: StateFlow<List<AccountActivity>> = repository.observeAccountActivity(currentUserId)
        .catch { error ->
            handleFlowError("accountActivity", error) { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val gameConfigs: StateFlow<List<GameConfig>> = repository.observeGameConfigs()
        .catch { error ->
            handleFlowError("games", error) { emit(defaultGameConfigs()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), defaultGameConfigs())

    val platformSettings: StateFlow<PlatformSettings> = repository.observePlatformSettings()
        .catch { error ->
            handleFlowError("platform_settings", error) { emit(PlatformSettings()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PlatformSettings())

    val history: StateFlow<List<GameRound>> = repository.observeHistory(currentUserId)
        .catch { error ->
            handleFlowError("game_history", error) { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val leaderboard: StateFlow<List<LeaderboardEntry>> = repository.observeLeaderboard()
        .catch { error ->
            handleFlowError("leaderboard", error) { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val userTickets: StateFlow<List<SupportTicket>> = repository.observeUserTickets(currentUserId)
        .catch { error ->
            handleFlowError("userTickets", error) { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val notifications: StateFlow<List<AppNotification>> = combine(
        combine(profileState, userTickets, history) { p, t, h -> Triple(p, t, h) },
        combine(accountActivity, platformSettings, settings) { a, ps, s -> Triple(a, ps, s) }
    ) { (profState, tickets, rounds), (activity, plat, prefs) ->
        val list = mutableListOf<AppNotification>()
        val profile = (profState as? UiState.Success)?.data
        if (profile != null && profile.status == AccountStatus.SUSPENDED.name) {
            list += AppNotification(
                id = "suspended",
                title = "Account Suspended",
                message = "Gameplay is temporarily paused. Please submit a support ticket.",
                isAlert = true
            )
        }
        if (prefs.notifyAnnouncements) {
            if (plat.maintenanceMode) {
                list += AppNotification(
                    id = "maintenance_mode",
                    title = "Maintenance Notice",
                    message = plat.maintenanceMessage.ifBlank { "Scheduled upgrade in progress." },
                    isAlert = true
                )
            }
            if (plat.announcementEnabled && plat.announcement.isNotBlank()) {
                list += AppNotification(
                    id = "platform_announcement",
                    title = "New Announcement",
                    message = plat.announcement
                )
            }
        }
        if (prefs.notifySecurity) {
            activity.filter {
                val type = ActivityEventType.fromRaw(it.eventType)
                type == ActivityEventType.SIGN_IN ||
                    type == ActivityEventType.PROFILE_UPDATED ||
                    type == ActivityEventType.ADMIN_ACTION
            }.take(3).forEach { ev ->
                list += AppNotification(
                    id = "sec_${ev.id}",
                    title = "Security • ${ActivityEventType.fromRaw(ev.eventType).label}",
                    message = ev.description
                )
            }
        }
        if (prefs.notifyRewards && profile != null) {
            val lastClaimMs = profile.lastDailyClaimAt?.toDate()?.time ?: 0L
            val ready = lastClaimMs == 0L || (System.currentTimeMillis() - lastClaimMs) >= DAILY_REFILL_COOLDOWN_MS
            if (ready) {
                list += AppNotification(
                    id = "daily_refill",
                    title = "Daily Token Drop Ready",
                    message = "Claim +2,500 free-play tokens from the Lounge header or Profile."
                )
            }
            tickets.filter { it.status == TicketStatus.RESOLVED.name && it.adminReply.isNotBlank() }
                .take(3)
                .forEach { t ->
                    list += AppNotification(
                        id = "ticket_${t.id}",
                        title = "Support Reply: ${t.subject}",
                        message = t.adminReply
                    )
                }
            rounds.filter { it.outcome == RoundOutcome.WIN.name && it.multiplier >= 3.0 }
                .take(2)
                .forEach { r ->
                    list += AppNotification(
                        id = "bigwin_${r.id}",
                        title = "Big Win • ${GameType.fromRaw(r.gameType).label}",
                        message = "Hit ${String.format(java.util.Locale.US, "%.2fx", r.multiplier)} (+${r.netDelta} TKN)!"
                    )
                }
        }
        list
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminUsers: StateFlow<List<UserProfile>> = _isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeAllUsers() else flowOf(emptyList())
        }
        .catch { error ->
            handleFlowError("adminUsers", error) { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminAllHistory: StateFlow<List<GameRound>> = _isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeAllGameHistory() else flowOf(emptyList())
        }
        .catch { error ->
            handleFlowError("adminAllHistory", error) { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminLogs: StateFlow<List<AdminLog>> = _isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeAdminLogs() else flowOf(emptyList())
        }
        .catch { error ->
            handleFlowError("adminLogs", error) { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val adminTickets: StateFlow<List<SupportTicket>> = _isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeAllTickets() else flowOf(emptyList())
        }
        .catch { error ->
            handleFlowError("adminTickets", error) { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private suspend fun handleFlowError(
        tag: String,
        error: Throwable,
        onError: suspend (String) -> Unit
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $tag", rootError)
        onError(rootError.message ?: "Unable to sync $tag")
    }

    private fun activeProfile(): UserProfile? =
        (profileState.value as? UiState.Success)?.data

    fun claimDailyBonus() {
        val profile = activeProfile() ?: return
        viewModelScope.launch {
            repository.claimDailyBonus(profile)
                .onSuccess { _toastEvents.tryEmit("+2,500 free-play tokens claimed!") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Daily refill not available yet.") }
        }
    }

    fun updateDisplayName(name: String) {
        viewModelScope.launch {
            repository.updateDisplayName(currentUserId, name)
                .onSuccess { _toastEvents.tryEmit("Display name updated.") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to update name.") }
        }
    }

    fun updateLocalAvatarPath(path: String) {
        viewModelScope.launch {
            settingsPrefs.setLocalAvatarPath(path)
            if (path.isNotBlank()) {
                _toastEvents.tryEmit("Profile picture updated on this device.")
            }
        }
    }

    fun updateProfilePhotoUrl(photoUrl: String) {
        viewModelScope.launch {
            repository.updateProfilePhotoUrl(currentUserId, photoUrl)
                .onSuccess {
                    _toastEvents.tryEmit(
                        if (photoUrl.isBlank()) "Profile picture reset to default."
                        else "Profile picture synced across devices!"
                    )
                }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to update profile picture.") }
        }
    }

    fun sendVerificationEmail() {
        viewModelScope.launch {
            repository.sendEmailVerification()
                .onSuccess { _toastEvents.tryEmit("Verification email sent! Check your inbox.") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Could not send verification email.") }
        }
    }

    fun refreshEmailVerification() {
        viewModelScope.launch {
            repository.refreshEmailVerification()
                .onSuccess { verified ->
                    _isEmailVerified.value = verified
                    _toastEvents.tryEmit(
                        if (verified) "Email verified! Your account is confirmed."
                        else "Email still unverified. Click the link in your inbox first."
                    )
                }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Could not refresh verification status.") }
        }
    }

    fun changePassword(current: String, next: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = repository.changePassword(current, next)
            res.onSuccess { _toastEvents.tryEmit("Password updated securely.") }
            onDone(res)
        }
    }

    fun sendPasswordReset(email: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = repository.sendPasswordReset(email)
            res.onSuccess { _toastEvents.tryEmit("Password reset email sent!") }
            onDone(res)
        }
    }

    fun recordGameRound(
        gameType: GameType,
        playAmount: Long,
        multiplier: Double,
        payout: Long,
        outcome: RoundOutcome,
        summary: String
    ) {
        val profile = activeProfile() ?: return
        viewModelScope.launch {
            repository.recordGameRound(
                profile = profile,
                gameType = gameType,
                playAmount = playAmount,
                multiplier = multiplier,
                payout = payout,
                outcome = outcome,
                summary = summary
            ).onFailure { err ->
                _toastEvents.tryEmit(err.localizedMessage ?: "Could not save round.")
            }
        }
    }

    fun submitTicket(subject: String, category: TicketCategory, message: String) {
        viewModelScope.launch {
            repository.submitSupportTicket(subject, category, message)
                .onSuccess { _toastEvents.tryEmit("Support ticket submitted!") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Could not send ticket.") }
        }
    }

    private fun persistSettings(updated: UserSettings) {
        viewModelScope.launch {
            repository.saveUserPreferences(currentUserId, updated).onFailure { err ->
                Log.w(TAG, "Cloud preference sync skipped: ${err.localizedMessage}")
            }
        }
    }

    fun toggleSound(enabled: Boolean) {
        val next = settings.value.copy(soundEnabled = enabled)
        viewModelScope.launch { settingsPrefs.setSoundEnabled(enabled) }
        persistSettings(next)
    }

    fun toggleHaptics(enabled: Boolean) {
        val next = settings.value.copy(hapticsEnabled = enabled)
        viewModelScope.launch { settingsPrefs.setHapticsEnabled(enabled) }
        persistSettings(next)
    }

    fun toggleAnimations(enabled: Boolean) {
        val next = settings.value.copy(animationsEnabled = enabled)
        viewModelScope.launch { settingsPrefs.setAnimationsEnabled(enabled) }
        persistSettings(next)
    }

    fun toggleDeepObsidian(enabled: Boolean) {
        val next = settings.value.copy(deepObsidianTheme = enabled)
        viewModelScope.launch { settingsPrefs.setDeepObsidianTheme(enabled) }
        persistSettings(next)
    }

    fun toggleNotifyAnnouncements(enabled: Boolean) {
        viewModelScope.launch { settingsPrefs.setNotifyAnnouncements(enabled) }
    }

    fun toggleNotifySecurity(enabled: Boolean) {
        viewModelScope.launch { settingsPrefs.setNotifySecurity(enabled) }
    }

    fun toggleNotifyRewards(enabled: Boolean) {
        viewModelScope.launch { settingsPrefs.setNotifyRewards(enabled) }
    }

    // ---- Admin actions ----
    fun adminToggleUserStatus(user: UserProfile) {
        val next = if (user.status == AccountStatus.SUSPENDED.name) AccountStatus.ACTIVE else AccountStatus.SUSPENDED
        viewModelScope.launch {
            repository.adminUpdateUserStatus(user, next)
                .onSuccess { _toastEvents.tryEmit("${user.displayName} is now ${next.name}.") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Action failed.") }
        }
    }

    fun adminGrantTokens(user: UserProfile, amount: Long) {
        viewModelScope.launch {
            repository.adminGrantBonusTokens(user, amount)
                .onSuccess { _toastEvents.tryEmit("Granted +$amount tokens to ${user.displayName}.") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Grant failed.") }
        }
    }

    fun adminResetTokens(user: UserProfile) {
        viewModelScope.launch {
            repository.adminResetTokens(user)
                .onSuccess { _toastEvents.tryEmit("Reset ${user.displayName} to 10,000 tokens.") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Reset failed.") }
        }
    }

    fun adminSeedGames() {
        viewModelScope.launch {
            repository.adminSeedDefaultGames()
                .onSuccess { _toastEvents.tryEmit("Default game catalog synced to /games.") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Sync failed.") }
        }
    }

    fun adminCreateGameConfig(config: GameConfig) {
        viewModelScope.launch {
            repository.adminCreateGameConfig(config)
                .onSuccess { _toastEvents.tryEmit("${config.title} added to catalog.") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to create game.") }
        }
    }

    fun adminSaveGameConfig(config: GameConfig) {
        viewModelScope.launch {
            repository.adminSaveGameConfig(config)
                .onSuccess { _toastEvents.tryEmit("${config.title} updated.") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Update failed.") }
        }
    }

    fun adminSavePlatformSettings(next: PlatformSettings) {
        val current = platformSettings.value
        viewModelScope.launch {
            repository.adminSavePlatformSettings(next, current)
                .onSuccess { _toastEvents.tryEmit("Platform settings saved & audited.") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Could not save settings.") }
        }
    }

    fun adminResolveTicket(ticketId: String, reply: String) {
        viewModelScope.launch {
            repository.adminResolveTicket(ticketId, reply)
                .onSuccess { _toastEvents.tryEmit("Ticket resolved.") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Could not resolve ticket.") }
        }
    }

    private companion object {
        const val TAG = "VeloraVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}

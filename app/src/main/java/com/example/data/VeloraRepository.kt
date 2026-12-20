package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class VeloraRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun handleStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    private fun WriteBatch.appendActivity(
        userId: String,
        eventType: ActivityEventType,
        description: String
    ) {
        val ref = db.collection("users").document(userId).collection("activity").document()
        set(
            ref,
            mapOf(
                "userId" to userId,
                "eventType" to eventType.name,
                "description" to description.trim().take(160).ifBlank { eventType.label },
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
    }

    private fun WriteBatch.appendAdminLog(
        action: AdminAction,
        targetId: String,
        details: String
    ) {
        val user = auth.currentUser ?: return
        val ref = db.collection("admin_logs").document()
        val payload = mutableMapOf<String, Any?>(
            "adminUid" to user.uid,
            "adminEmail" to user.email?.take(120)?.takeIf { it.isNotBlank() },
            "action" to action.name,
            "targetId" to targetId.take(128).ifBlank { "system" },
            "details" to details.trim().take(200).ifBlank { action.label },
            "createdAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        set(ref, payload)
    }

    suspend fun checkIsAdmin(uid: String): Boolean {
        val user = auth.currentUser ?: return false
        try {
            val tokenResult = user.getIdToken(false).await()
            val claims = tokenResult.claims
            if (claims["admin"] == true || claims["role"] == "admin") return true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Fall through to registry/verified email check
        }
        if (user.isEmailVerified && user.email == ADMIN_EMAIL_ALLOWLIST) return true
        return try {
            val snap = db.collection("admins").document(uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val userRef = db.collection("users").document(uid)
        val lbRef = db.collection("leaderboard").document(uid)
        return try {
            val existing = userRef.get().await()
            val safeName = (user.displayName ?: user.email?.substringBefore("@") ?: "Player")
                .trim()
                .take(40)
                .ifBlank { "Player" }
            val safeEmail = user.email?.trim()?.take(120)
            val safePhoto = user.photoUrl?.toString()?.take(500)
            val provider = user.providerData
                .firstOrNull { it.providerId != "firebase" }?.providerId
                ?: "google.com"

            val batch = db.batch()
            if (!existing.exists()) {
                val profilePayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail?.takeIf { it.isNotBlank() },
                    "photoUrl" to safePhoto?.takeIf { it.isNotBlank() },
                    "authProvider" to provider.take(40),
                    "tokens" to STARTING_TOKENS,
                    "totalRounds" to 0L,
                    "totalWins" to 0L,
                    "bestMultiplier" to 0.0,
                    "status" to AccountStatus.ACTIVE.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }

                val leaderboardPayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "photoUrl" to safePhoto?.takeIf { it.isNotBlank() },
                    "tokens" to STARTING_TOKENS,
                    "totalWins" to 0L,
                    "totalRounds" to 0L,
                    "bestMultiplier" to 0.0,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }

                batch.set(userRef, profilePayload)
                batch.set(lbRef, leaderboardPayload)
                batch.appendActivity(uid, ActivityEventType.SIGN_IN, "Account created & granted 10,000 starter tokens")
                batch.commit().await()
            } else {
                val lbSnap = lbRef.get().await()
                if (!lbSnap.exists()) {
                    val profile = existing.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: UserProfile(userId = uid, displayName = safeName)
                    val lbPayload = mutableMapOf<String, Any?>(
                        "userId" to uid,
                        "displayName" to profile.displayName.take(40).ifBlank { safeName },
                        "photoUrl" to profile.photoUrl.takeIf { it.isNotBlank() },
                        "tokens" to profile.tokens,
                        "totalWins" to profile.totalWins,
                        "totalRounds" to profile.totalRounds,
                        "bestMultiplier" to profile.bestMultiplier,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    batch.set(lbRef, lbPayload)
                }
                batch.appendActivity(uid, ActivityEventType.SIGN_IN, "Signed in via $provider")
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userRef.path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleStreamError(error, OperationType.GET, path, uid)
                }
        )
    }

    fun observeAccountActivity(userId: String): Flow<List<AccountActivity>> = flow {
        val uid = requireUserId()
        val path = "users/$userId/activity"
        emitAll(
            db.collection("users").document(userId).collection("activity")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AccountActivity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeUserPreferences(userId: String): Flow<UserSettings?> = flow {
        val uid = requireUserId()
        val path = "users/$userId/preferences/settings"
        emitAll(
            db.collection("users").document(userId).collection("preferences").document("settings")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else {
                        val remote = snapshot.toObject(
                            RemoteUserPreferences::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: return@map null
                        UserSettings(
                            soundEnabled = remote.soundEnabled,
                            hapticsEnabled = remote.hapticsEnabled,
                            animationsEnabled = remote.animationsEnabled,
                            deepObsidianTheme = remote.deepObsidianTheme,
                            defaultPlayAmount = remote.defaultPlayAmount.coerceIn(10L, 5000L)
                        )
                    }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.GET, path, uid)
                }
        )
    }

    suspend fun saveUserPreferences(userId: String, settings: UserSettings): Result<Unit> {
        val path = "users/$userId/preferences/settings"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Account changed; please retry." }
            val payload = mapOf(
                "userId" to uid,
                "soundEnabled" to settings.soundEnabled,
                "hapticsEnabled" to settings.hapticsEnabled,
                "animationsEnabled" to settings.animationsEnabled,
                "deepObsidianTheme" to settings.deepObsidianTheme,
                "defaultPlayAmount" to settings.defaultPlayAmount.coerceIn(10L, 5000L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(userId).collection("preferences").document("settings")
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeHistory(userId: String): Flow<List<GameRound>> = flow {
        val uid = requireUserId()
        val path = "game_history"
        emitAll(
            db.collection("game_history")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GameRound::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereGreaterThanOrEqualTo("tokens", 0L)
                .orderBy("tokens", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeGameConfigs(): Flow<List<GameConfig>> = flow {
        val uid = requireUserId()
        val path = "games"
        emitAll(
            db.collection("games")
                .whereGreaterThanOrEqualTo("sortOrder", 0L)
                .orderBy("sortOrder", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    val docs = snapshot.toObjects(
                        GameConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    if (docs.isEmpty()) defaultGameConfigs()
                    else docs
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observePlatformSettings(): Flow<PlatformSettings> = flow {
        val uid = requireUserId()
        val path = "platform_settings/global"
        emitAll(
            db.collection("platform_settings").document("global")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) PlatformSettings()
                    else snapshot.toObject(
                        PlatformSettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: PlatformSettings()
                }
                .catch { error ->
                    handleStreamError(error, OperationType.GET, path, uid)
                }
        )
    }

    fun observeUserTickets(userId: String): Flow<List<SupportTicket>> = flow {
        val uid = requireUserId()
        val path = "support_tickets"
        emitAll(
            db.collection("support_tickets")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SupportTicket::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                }
        )
    }

    suspend fun updateDisplayName(userId: String, newName: String): Result<Unit> {
        val cleaned = newName.trim().take(40)
        if (cleaned.isEmpty()) return Result.failure(IllegalArgumentException("Display name cannot be empty"))
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Account changed; please retry." }
            val batch = db.batch()
            batch.update(
                db.collection("users").document(userId),
                mapOf(
                    "displayName" to cleaned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("leaderboard").document(userId),
                mapOf(
                    "displayName" to cleaned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.appendActivity(userId, ActivityEventType.PROFILE_UPDATED, "Display name updated to $cleaned")
            batch.commit().await()
            try {
                val user = auth.currentUser
                if (user != null && user.uid == userId) {
                    user.updateProfile(userProfileChangeRequest { displayName = cleaned }).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Firestore remains the primary source of truth if Auth profile sync fails transiently
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePhotoUrl(userId: String, photoUrl: String): Result<Unit> {
        val cleaned = photoUrl.trim()
        if (cleaned.isNotEmpty()) {
            val isHttps = cleaned.startsWith("https://", ignoreCase = true)
            if (!isHttps || cleaned.length > 500) {
                return Result.failure(IllegalArgumentException("Enter a valid HTTPS image URL (max 500 chars)."))
            }
        }
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Account changed; please retry." }
            val value: Any = if (cleaned.isEmpty()) FieldValue.delete() else cleaned
            val batch = db.batch()
            batch.update(
                db.collection("users").document(userId),
                mapOf(
                    "photoUrl" to value,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("leaderboard").document(userId),
                mapOf(
                    "photoUrl" to value,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val activityDesc = if (cleaned.isEmpty()) "Removed custom profile picture" else "Updated profile picture URL"
            batch.appendActivity(userId, ActivityEventType.PROFILE_UPDATED, activityDesc)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> {
        val cleaned = email.trim()
        if (cleaned.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(cleaned).matches()) {
            return Result.failure(IllegalArgumentException("Enter a valid email address."))
        }
        return try {
            auth.sendPasswordResetEmail(cleaned).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendEmailVerification(): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Please sign in first."))
        if (user.isEmailVerified) {
            return Result.success(Unit)
        }
        return try {
            user.sendEmailVerification().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun refreshEmailVerification(): Result<Boolean> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Please sign in first."))
        return try {
            user.reload().await()
            Result.success(auth.currentUser?.isEmailVerified == true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun hasPasswordProvider(): Boolean =
        auth.currentUser?.providerData?.any { it.providerId == "password" } == true

    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> {
        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("Please sign in first."))
        val email = user.email?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("No email address associated with this account."))
        if (!hasPasswordProvider()) {
            return Result.failure(
                IllegalStateException("This account uses Google Sign-In. Manage your password in your Google Account.")
            )
        }
        if (currentPassword.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your current password."))
        }
        if (newPassword.length < 8) {
            return Result.failure(IllegalArgumentException("New password must be at least 8 characters."))
        }
        return try {
            val credential = EmailAuthProvider.getCredential(email, currentPassword)
            user.reauthenticate(credential).await()
            user.updatePassword(newPassword).await()
            val batch = db.batch()
            batch.appendActivity(user.uid, ActivityEventType.PROFILE_UPDATED, "Account password updated securely")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun claimDailyBonus(profile: UserProfile): Result<Long> {
        val userId = profile.userId
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Account changed; please retry." }
            val lastClaimMs = profile.lastDailyClaimAt?.toDate()?.time ?: 0L
            val nowMs = System.currentTimeMillis()
            if (lastClaimMs > 0L && nowMs - lastClaimMs < DAILY_REFILL_COOLDOWN_MS) {
                return Result.failure(IllegalStateException("Daily refill already claimed today."))
            }
            val newTokens = (profile.tokens + DAILY_REFILL_TOKENS).coerceAtMost(1_000_000_000L)
            val batch = db.batch()
            batch.update(
                db.collection("users").document(userId),
                mapOf(
                    "tokens" to newTokens,
                    "lastDailyClaimAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("leaderboard").document(userId),
                mapOf(
                    "tokens" to newTokens,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.appendActivity(userId, ActivityEventType.DAILY_REFILL, "Claimed +2,500 daily free-play tokens")
            batch.commit().await()
            Result.success(newTokens)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordGameRound(
        profile: UserProfile,
        gameType: GameType,
        playAmount: Long,
        multiplier: Double,
        payout: Long,
        outcome: RoundOutcome,
        summary: String
    ): Result<Long> {
        val userId = profile.userId
        val safePlay = playAmount.coerceIn(1L, 100_000L)
        val safePayout = payout.coerceIn(0L, 100_000_000L)
        val safeMult = multiplier.coerceIn(0.0, 1000.0)
        val netDelta = safePayout - safePlay
        val newTokens = (profile.tokens + netDelta).coerceIn(0L, 1_000_000_000L)
        val newRounds = profile.totalRounds + 1L
        val newWins = profile.totalWins + if (outcome == RoundOutcome.WIN) 1L else 0L
        val newBestMult = maxOf(profile.bestMultiplier, if (outcome == RoundOutcome.WIN) safeMult else 0.0)
        val safeSummary = summary.trim().take(140).ifBlank { gameType.label }

        val path = "game_history"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Account changed; please retry." }
            val userRef = db.collection("users").document(userId)
            val lbRef = db.collection("leaderboard").document(userId)
            val roundRef = db.collection("game_history").document()

            val batch = db.batch()
            batch.set(
                roundRef,
                mapOf(
                    "userId" to uid,
                    "gameType" to gameType.name,
                    "playAmount" to safePlay,
                    "multiplier" to safeMult,
                    "payout" to safePayout,
                    "netDelta" to netDelta,
                    "outcome" to outcome.name,
                    "summary" to safeSummary,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "tokens" to newTokens,
                    "totalRounds" to newRounds,
                    "totalWins" to newWins,
                    "bestMultiplier" to newBestMult,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                lbRef,
                mapOf(
                    "displayName" to profile.displayName.take(40).ifBlank { "Player" },
                    "tokens" to newTokens,
                    "totalWins" to newWins,
                    "totalRounds" to newRounds,
                    "bestMultiplier" to newBestMult,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val deltaLabel = if (netDelta >= 0) "+$netDelta" else "$netDelta"
            batch.appendActivity(userId, ActivityEventType.GAME_ROUND, "${gameType.label}: ${outcome.name} ($deltaLabel TKN)")
            batch.commit().await()
            Result.success(newTokens)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitSupportTicket(
        subject: String,
        category: TicketCategory,
        message: String
    ): Result<Unit> {
        val cleanSubject = subject.trim().take(80)
        val cleanMessage = message.trim().take(600)
        if (cleanSubject.length < 3) {
            return Result.failure(IllegalArgumentException("Subject must be at least 3 characters."))
        }
        if (cleanMessage.length < 5) {
            return Result.failure(IllegalArgumentException("Please provide at least 5 characters."))
        }
        val path = "support_tickets"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            val ref = db.collection("support_tickets").document()
            batch.set(
                ref,
                mapOf(
                    "userId" to uid,
                    "subject" to cleanSubject,
                    "category" to category.name,
                    "message" to cleanMessage,
                    "status" to TicketStatus.OPEN.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.appendActivity(uid, ActivityEventType.SUPPORT_TICKET, "Opened support ticket: $cleanSubject")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // ---- Admin-Only Operations (enforced by Firestore isAdmin() + audited in admin_logs) ----

    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.tokens }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeAllGameHistory(): Flow<List<GameRound>> = flow {
        val uid = requireUserId()
        val path = "game_history"
        emitAll(
            db.collection("game_history")
                .limit(200)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GameRound::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeAdminLogs(): Flow<List<AdminLog>> = flow {
        val uid = requireUserId()
        val path = "admin_logs"
        emitAll(
            db.collection("admin_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(60)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AdminLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeAllTickets(): Flow<List<SupportTicket>> = flow {
        val uid = requireUserId()
        val path = "support_tickets"
        emitAll(
            db.collection("support_tickets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SupportTicket::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                }
        )
    }

    suspend fun adminUpdateUserStatus(user: UserProfile, status: AccountStatus): Result<Unit> {
        val targetUid = user.userId
        val path = "users/$targetUid"
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("users").document(targetUid),
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val action = if (status == AccountStatus.SUSPENDED) AdminAction.USER_SUSPENDED else AdminAction.USER_ACTIVATED
            batch.appendAdminLog(action, targetUid, "Set ${user.displayName} status to ${status.name}")
            batch.appendActivity(targetUid, ActivityEventType.ADMIN_ACTION, "Account status set to ${status.name} by admin")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminGrantBonusTokens(user: UserProfile, amount: Long): Result<Unit> {
        val path = "users/${user.userId}"
        return try {
            requireUserId()
            val updated = (user.tokens + amount).coerceIn(0L, 1_000_000_000L)
            val batch = db.batch()
            batch.update(
                db.collection("users").document(user.userId),
                mapOf(
                    "tokens" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("leaderboard").document(user.userId),
                mapOf(
                    "tokens" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.appendAdminLog(AdminAction.TOKENS_GRANTED, user.userId, "Granted +$amount tokens to ${user.displayName}")
            batch.appendActivity(user.userId, ActivityEventType.ADMIN_ACTION, "Admin granted +$amount bonus tokens")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminResetTokens(user: UserProfile): Result<Unit> {
        val path = "users/${user.userId}"
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("users").document(user.userId),
                mapOf(
                    "tokens" to STARTING_TOKENS,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("leaderboard").document(user.userId),
                mapOf(
                    "tokens" to STARTING_TOKENS,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.appendAdminLog(AdminAction.TOKENS_RESET, user.userId, "Reset ${user.displayName} balance to 10,000 tokens")
            batch.appendActivity(user.userId, ActivityEventType.ADMIN_ACTION, "Balance reset to 10,000 tokens by admin")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSeedDefaultGames(): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            defaultGameConfigs().forEach { cfg ->
                val ref = db.collection("games").document(cfg.gameId)
                val payload = mutableMapOf<String, Any?>(
                    "gameId" to cfg.gameId,
                    "title" to cfg.title.take(40),
                    "category" to cfg.category.take(30),
                    "tagline" to cfg.tagline.take(120),
                    "enabled" to cfg.enabled,
                    "maxPlay" to cfg.maxPlay.coerceIn(10L, 100_000L),
                    "badge" to cfg.badge.take(24).takeIf { it.isNotBlank() },
                    "sortOrder" to cfg.sortOrder.coerceIn(0L, 100L),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                batch.set(ref, payload)
            }
            batch.appendAdminLog(AdminAction.GAMES_SYNCED, "games", "Synced 6 default arcade games to /games")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "games")
            Result.failure(e)
        }
    }

    suspend fun adminSavePlatformSettings(
        settings: PlatformSettings,
        previous: PlatformSettings
    ): Result<Unit> {
        val path = "platform_settings/global"
        return try {
            requireUserId()
            val cleanTitle = settings.siteTitle.trim().take(40).ifBlank { "VELORA" }
            val cleanAnnouncement = settings.announcement.trim().take(240)
            val cleanMaintMsg = settings.maintenanceMessage.trim().take(240)
            val payload = mutableMapOf<String, Any?>(
                "siteTitle" to cleanTitle,
                "announcement" to cleanAnnouncement.takeIf { it.isNotBlank() },
                "announcementEnabled" to settings.announcementEnabled,
                "maintenanceMode" to settings.maintenanceMode,
                "maintenanceMessage" to cleanMaintMsg.takeIf { it.isNotBlank() },
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val action = when {
                settings.maintenanceMode != previous.maintenanceMode -> AdminAction.MAINTENANCE_TOGGLED
                settings.announcement != previous.announcement || settings.announcementEnabled != previous.announcementEnabled -> AdminAction.ANNOUNCEMENT_UPDATED
                else -> AdminAction.SETTINGS_UPDATED
            }
            val details = when (action) {
                AdminAction.MAINTENANCE_TOGGLED -> "Maintenance mode set to ${if (settings.maintenanceMode) "ON" else "OFF"}"
                AdminAction.ANNOUNCEMENT_UPDATED -> "Announcement ${if (settings.announcementEnabled) "enabled" else "hidden"}: ${cleanAnnouncement.take(80)}"
                else -> "Updated site title to $cleanTitle"
            }

            val batch = db.batch()
            batch.set(db.collection("platform_settings").document("global"), payload)
            batch.appendAdminLog(action, "global", details)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminCreateGameConfig(config: GameConfig): Result<Unit> {
        val slug = config.gameId.trim().uppercase().replace(Regex("[^A-Z0-9_]"), "_").take(24)
        if (slug.length < 2) {
            return Result.failure(IllegalArgumentException("Game ID must be at least 2 uppercase letters/digits."))
        }
        val path = "games/$slug"
        return try {
            requireUserId()
            val cleanTitle = config.title.trim().take(40).ifBlank { slug }
            val cleanThumb = config.thumbnailUrl.trim().take(500)
            val payload = mutableMapOf<String, Any?>(
                "gameId" to slug,
                "title" to cleanTitle,
                "category" to config.category.trim().take(30).ifBlank { "Arcade" },
                "tagline" to config.tagline.trim().take(120).ifBlank { "Free-to-play arcade game." },
                "thumbnailUrl" to cleanThumb.takeIf { it.isNotBlank() },
                "enabled" to config.enabled,
                "maxPlay" to config.maxPlay.coerceIn(10L, 100_000L),
                "badge" to config.badge.trim().take(24).takeIf { it.isNotBlank() },
                "sortOrder" to config.sortOrder.coerceIn(0L, 100L),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            val batch = db.batch()
            batch.set(db.collection("games").document(slug), payload)
            batch.appendAdminLog(AdminAction.GAME_CREATED, slug, "Added new game $cleanTitle (${config.category})")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSaveGameConfig(config: GameConfig): Result<Unit> {
        val path = "games/${config.gameId}"
        return try {
            requireUserId()
            val cleanTitle = config.title.trim().take(40).ifBlank { config.gameId }
            val cleanThumb = config.thumbnailUrl.trim().take(500)
            val payload = mutableMapOf<String, Any?>(
                "gameId" to config.gameId,
                "title" to cleanTitle,
                "category" to config.category.trim().take(30).ifBlank { "Originals" },
                "tagline" to config.tagline.trim().take(120).ifBlank { "Free-to-play arcade game." },
                "thumbnailUrl" to cleanThumb.takeIf { it.isNotBlank() },
                "enabled" to config.enabled,
                "maxPlay" to config.maxPlay.coerceIn(10L, 100_000L),
                "badge" to config.badge.trim().take(24).takeIf { it.isNotBlank() },
                "sortOrder" to config.sortOrder.coerceIn(0L, 100L),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            val batch = db.batch()
            batch.set(db.collection("games").document(config.gameId), payload)
            batch.appendAdminLog(
                AdminAction.GAME_UPDATED,
                config.gameId,
                "Updated $cleanTitle (enabled=${config.enabled}, maxPlay=${config.maxPlay})"
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminResolveTicket(ticketId: String, reply: String): Result<Unit> {
        val path = "support_tickets/$ticketId"
        return try {
            requireUserId()
            val cleanReply = reply.trim().take(400).ifBlank { "Resolved by VELORA support team." }
            val batch = db.batch()
            batch.update(
                db.collection("support_tickets").document(ticketId),
                mapOf(
                    "status" to TicketStatus.RESOLVED.name,
                    "adminReply" to cleanReply,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.appendAdminLog(AdminAction.TICKET_RESOLVED, ticketId, "Resolved support ticket $ticketId")
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}

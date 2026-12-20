package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import java.io.File
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AccountActivity
import com.example.data.AccountStatus
import com.example.data.ActivityEventType
import com.example.data.DAILY_REFILL_TOKENS
import com.example.data.UserProfile
import com.example.data.UserSettings
import com.example.ui.components.GlassCard
import com.example.ui.components.formatMultiplier
import com.example.ui.components.formatTokens
import com.example.ui.theme.VeloraBorder
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraLavender
import com.example.ui.theme.VeloraLoss
import com.example.ui.theme.VeloraLossSoft
import com.example.ui.theme.VeloraOrchid
import com.example.ui.theme.VeloraPurple
import com.example.ui.theme.VeloraSurface
import com.example.ui.theme.VeloraSurfaceElevated
import com.example.ui.theme.VeloraTextMuted
import com.example.ui.theme.VeloraTextPrimary
import com.example.ui.theme.VeloraTextSecondary
import com.example.ui.theme.VeloraViolet
import com.example.ui.theme.VeloraVoid
import com.example.ui.theme.VeloraWin
import com.example.ui.theme.VeloraWinSoft
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ProfileSettingsScreen(
    profile: UserProfile,
    activity: List<AccountActivity>,
    settings: UserSettings,
    isAdmin: Boolean,
    isEmailVerified: Boolean = true,
    hasPasswordProvider: Boolean = false,
    authCreatedAtMs: Long? = null,
    onUpdateDisplayName: (String) -> Unit,
    onUpdateLocalAvatarPath: (String) -> Unit = {},
    onUpdateRemotePhotoUrl: (String) -> Unit = {},
    onSendVerificationEmail: () -> Unit = {},
    onRefreshVerificationStatus: () -> Unit = {},
    onChangePassword: (String, String, (Result<Unit>) -> Unit) -> Unit = { _, _, _ -> },
    onSendPasswordReset: (String, (Result<Unit>) -> Unit) -> Unit = { _, _ -> },
    onClaimDailyBonus: () -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleAnimations: (Boolean) -> Unit,
    onToggleDeepObsidian: (Boolean) -> Unit,
    onToggleNotifyAnnouncements: (Boolean) -> Unit = {},
    onToggleNotifySecurity: (Boolean) -> Unit = {},
    onToggleNotifyRewards: (Boolean) -> Unit = {},
    onOpenAiCoach: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit
) {
    var showEditProfile by remember { mutableStateOf(false) }
    var showAvatarDialog by remember { mutableStateOf(false) }
    var showChangePassword by remember { mutableStateOf(false) }

    val status = AccountStatus.fromRaw(profile.status)
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }
    val activityFormat = remember { SimpleDateFormat("MMM d, HH:mm", Locale.US) }
    val joinedLabel = remember(profile.createdAt, authCreatedAtMs) {
        profile.createdAt?.toDate()?.let { dateFormat.format(it) }
            ?: authCreatedAtMs?.let { dateFormat.format(java.util.Date(it)) }
            ?: "Today"
    }
    val avatarModel: Any? = remember(settings.localAvatarPath, profile.photoUrl) {
        when {
            settings.localAvatarPath.isNotBlank() && File(settings.localAvatarPath).exists() -> File(settings.localAvatarPath)
            profile.photoUrl.isNotBlank() -> profile.photoUrl
            else -> null
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("PROFILE & SETTINGS", style = MaterialTheme.typography.headlineLarge, color = VeloraTextPrimary)
        }

        // Player header card
        item {
            GlassCard(borderColor = VeloraPurple.copy(alpha = 0.45f), contentPadding = 18.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clickable { showAvatarDialog = true }
                                .testTag("profile_avatar_picker_button")
                        ) {
                            if (avatarModel != null) {
                                AsyncImage(
                                    model = avatarModel,
                                    contentDescription = "Player avatar, tap to change",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(VeloraSurfaceElevated)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(VeloraViolet, VeloraOrchid))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = profile.displayName.firstOrNull()?.uppercase() ?: "V",
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = VeloraVoid
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = VeloraViolet,
                                border = BorderStroke(1.5.dp, VeloraVoid),
                                modifier = Modifier
                                    .size(24.dp)
                                    .align(Alignment.BottomEnd)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoCamera,
                                        contentDescription = "Change profile picture",
                                        tint = VeloraTextPrimary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.displayName, style = MaterialTheme.typography.titleLarge, color = VeloraTextPrimary)
                            if (profile.email.isNotBlank()) {
                                Text(profile.email, style = MaterialTheme.typography.bodyMedium, color = VeloraTextMuted)
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(50.dp),
                                    color = if (status == AccountStatus.ACTIVE) VeloraWinSoft else VeloraLossSoft
                                ) {
                                    Text(
                                        text = if (status == AccountStatus.ACTIVE) "ACTIVE" else "SUSPENDED",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = if (status == AccountStatus.ACTIVE) VeloraWin else VeloraLoss,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50.dp),
                                    color = if (isEmailVerified) VeloraWinSoft else VeloraGold.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = if (isEmailVerified) "EMAIL VERIFIED" else "UNVERIFIED",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = if (isEmailVerified) VeloraWin else VeloraGold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = { showEditProfile = true },
                            modifier = Modifier.testTag("edit_profile_icon_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit profile", tint = VeloraLavender)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ProfileStatTile("TOKENS", formatTokens(profile.tokens), VeloraGold, Modifier.weight(1f))
                        ProfileStatTile("ROUNDS", "${profile.totalRounds}", VeloraLavender, Modifier.weight(1f))
                        ProfileStatTile("BEST", formatMultiplier(profile.bestMultiplier), VeloraOrchid, Modifier.weight(1f))
                    }
                }
            }
        }

        // Account information card
        item {
            GlassCard(contentPadding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = VeloraLavender, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ACCOUNT INFORMATION", style = MaterialTheme.typography.labelSmall, color = VeloraTextMuted)
                    }
                    AccountInfoRow("Account ID", profile.userId.take(16) + if (profile.userId.length > 16) "…" else "")
                    HorizontalDivider(color = VeloraBorder.copy(alpha = 0.5f))
                    AccountInfoRow("Sign-In Provider", profile.authProvider.ifBlank { "google.com" })
                    HorizontalDivider(color = VeloraBorder.copy(alpha = 0.5f))
                    AccountInfoRow("Member Since", joinedLabel)
                    HorizontalDivider(color = VeloraBorder.copy(alpha = 0.5f))
                    AccountInfoRow("Email Verification", if (isEmailVerified) "Verified" else "Pending")
                    HorizontalDivider(color = VeloraBorder.copy(alpha = 0.5f))
                    AccountInfoRow("Total Wins", "${profile.totalWins}")
                }
            }
        }

        // Email verification prompt card when unverified
        if (!isEmailVerified) {
            item {
                GlassCard(borderColor = VeloraGold.copy(alpha = 0.55f), contentPadding = 14.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = VeloraGold, modifier = Modifier.size(18.dp))
                            Text("Verify Your Email Address", style = MaterialTheme.typography.titleSmall, color = VeloraTextPrimary)
                        }
                        Text(
                            "Confirm your email to protect account recovery and unlock full verification status.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VeloraTextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                onClick = onSendVerificationEmail,
                                modifier = Modifier.testTag("send_verification_email_button")
                            ) {
                                Icon(Icons.Rounded.MarkEmailRead, null, tint = VeloraGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Send Verification", color = VeloraGold)
                            }
                            TextButton(
                                onClick = onRefreshVerificationStatus,
                                modifier = Modifier.testTag("refresh_verification_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, null, tint = VeloraLavender, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Refresh Status", color = VeloraLavender)
                            }
                        }
                    }
                }
            }
        }

        // Edit Profile & Security shortcuts
        item {
            ActionRowCard(
                icon = Icons.Rounded.VerifiedUser,
                iconTint = VeloraLavender,
                title = "Edit Profile & Avatar",
                subtitle = "Update username or choose a new profile picture",
                testTag = "edit_profile_row_card",
                onClick = { showEditProfile = true }
            )
        }

        item {
            ActionRowCard(
                icon = Icons.Rounded.LockReset,
                iconTint = VeloraOrchid,
                title = "Change Password",
                subtitle = if (hasPasswordProvider) "Re-authenticate and set a new password" else "Managed securely via Google Sign-In",
                testTag = "change_password_row_card",
                onClick = { showChangePassword = true }
            )
        }

        // Daily bonus shortcut
        item {
            ActionRowCard(
                icon = Icons.Rounded.CardGiftcard,
                iconTint = VeloraGold,
                title = "Daily Token Refill",
                subtitle = "Claim +${formatTokens(DAILY_REFILL_TOKENS)} free-play tokens every 24h",
                onClick = onClaimDailyBonus
            )
        }

        // Admin Panel shortcut (visible only to verified admins)
        if (isAdmin) {
            item {
                ActionRowCard(
                    icon = Icons.Rounded.AdminPanelSettings,
                    iconTint = VeloraOrchid,
                    title = "Admin Dashboard",
                    subtitle = "Search users, platform stats, manage games & audit logs",
                    borderColor = VeloraOrchid.copy(alpha = 0.6f),
                    testTag = "open_admin_dashboard_card",
                    onClick = onOpenAdmin
                )
            }
        }

        // AI Strategy Coach shortcut
        item {
            ActionRowCard(
                icon = Icons.Rounded.AutoAwesome,
                iconTint = VeloraOrchid,
                title = "AI Strategy Coach",
                subtitle = "Live odds, game rules & personalized stat insights",
                borderColor = VeloraPurple.copy(alpha = 0.55f),
                testTag = "open_ai_coach_profile_card",
                onClick = onOpenAiCoach
            )
        }

        // Support shortcut
        item {
            ActionRowCard(
                icon = Icons.Rounded.SupportAgent,
                iconTint = VeloraLavender,
                title = "Support & FAQ",
                subtitle = "Submit tickets, view replies, & free-play rules",
                testTag = "open_support_card",
                onClick = onOpenSupport
            )
        }

        // Live Account Activity feed from Firestore
        item {
            GlassCard(contentPadding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = VeloraLavender, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ACCOUNT ACTIVITY", style = MaterialTheme.typography.labelSmall, color = VeloraTextMuted)
                    }
                    if (activity.isEmpty()) {
                        Text(
                            "No activity events recorded yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VeloraTextSecondary
                        )
                    } else {
                        activity.take(8).forEachIndexed { idx, event ->
                            val eventType = ActivityEventType.fromRaw(event.eventType)
                            val ts = event.createdAt?.toDate()?.let { activityFormat.format(it) } ?: "Just now"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = event.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = VeloraTextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${eventType.label} • $ts",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = VeloraTextMuted
                                    )
                                }
                            }
                            if (idx < minOf(activity.size, 8) - 1) {
                                HorizontalDivider(color = VeloraBorder.copy(alpha = 0.45f))
                            }
                        }
                    }
                }
            }
        }

        // Cloud-Synced Preferences
        item {
            GlassCard(contentPadding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("GAMEPLAY & APPEARANCE", style = MaterialTheme.typography.labelSmall, color = VeloraTextMuted)
                        Text("CLOUD SYNCED", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = VeloraWin)
                    }
                    SettingToggleRow(
                        title = "Game Sound Effects",
                        subtitle = "Neon audio cues for taps, gems, wins & losses",
                        checked = settings.soundEnabled,
                        onCheckedChange = onToggleSound
                    )
                    SettingToggleRow(
                        title = "Haptic Feedback",
                        subtitle = "Subtle tactile vibrations on spins & wins",
                        checked = settings.hapticsEnabled,
                        onCheckedChange = onToggleHaptics
                    )
                    SettingToggleRow(
                        title = "Enhanced Animations",
                        subtitle = "Smooth wheel spins, reel stops & transitions",
                        checked = settings.animationsEnabled,
                        onCheckedChange = onToggleAnimations
                    )
                    SettingToggleRow(
                        title = "Deep Obsidian Mode",
                        subtitle = "Ultra-dark void backdrop (off for Royal Midnight)",
                        checked = settings.deepObsidianTheme,
                        onCheckedChange = onToggleDeepObsidian
                    )
                }
            }
        }

        // Notification Preferences
        item {
            GlassCard(contentPadding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("NOTIFICATION PREFERENCES", style = MaterialTheme.typography.labelSmall, color = VeloraTextMuted)
                    SettingToggleRow(
                        title = "Announcements & New Games",
                        subtitle = "Platform banners, launches & maintenance notices",
                        checked = settings.notifyAnnouncements,
                        onCheckedChange = onToggleNotifyAnnouncements
                    )
                    SettingToggleRow(
                        title = "Account Security Alerts",
                        subtitle = "Sign-ins, profile edits & account status updates",
                        checked = settings.notifySecurity,
                        onCheckedChange = onToggleNotifySecurity
                    )
                    SettingToggleRow(
                        title = "Rewards & Support Replies",
                        subtitle = "Daily token drops, big wins & ticket responses",
                        checked = settings.notifyRewards,
                        onCheckedChange = onToggleNotifyRewards
                    )
                }
            }
        }

        // Sign out button
        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, VeloraLoss.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = VeloraLoss)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", style = MaterialTheme.typography.labelLarge, color = VeloraLoss)
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }

    if (showEditProfile) {
        EditProfileDialog(
            profile = profile,
            onSaveName = onUpdateDisplayName,
            onOpenAvatarEditor = { showAvatarDialog = true },
            onDismiss = { showEditProfile = false }
        )
    }

    if (showAvatarDialog) {
        UpdateAvatarDialog(
            profile = profile,
            localAvatarPath = settings.localAvatarPath,
            onSaveLocalAvatar = onUpdateLocalAvatarPath,
            onSaveRemotePhotoUrl = onUpdateRemotePhotoUrl,
            onDismiss = { showAvatarDialog = false }
        )
    }

    if (showChangePassword) {
        ChangePasswordDialog(
            email = profile.email,
            hasPasswordProvider = hasPasswordProvider,
            onChangePassword = onChangePassword,
            onSendResetEmail = onSendPasswordReset,
            onDismiss = { showChangePassword = false }
        )
    }
}

@Composable
private fun AccountInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = VeloraTextSecondary)
        Text(value, style = MaterialTheme.typography.labelMedium, color = VeloraTextPrimary)
    }
}

@Composable
private fun ProfileStatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = VeloraSurfaceElevated,
        border = BorderStroke(1.dp, VeloraBorder)
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = VeloraTextMuted)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = color)
        }
    }
}

@Composable
private fun ActionRowCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    borderColor: Color = VeloraBorder,
    testTag: String = "",
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .let { if (testTag.isNotBlank()) it.testTag(testTag) else it },
        shape = RoundedCornerShape(18.dp),
        color = VeloraSurface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = VeloraTextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = VeloraTextSecondary)
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, null, tint = VeloraTextMuted, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = VeloraTextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = VeloraTextSecondary)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = VeloraVoid,
                checkedTrackColor = VeloraPurple,
                uncheckedThumbColor = VeloraTextSecondary,
                uncheckedTrackColor = VeloraSurfaceElevated
            )
        )
    }
}

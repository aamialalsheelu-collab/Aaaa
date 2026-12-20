package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AccountStatus
import com.example.data.AdminAction
import com.example.data.AdminLog
import com.example.data.GameConfig
import com.example.data.GameRound
import com.example.data.PlatformSettings
import com.example.data.SupportTicket
import com.example.data.TicketStatus
import com.example.data.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonActionButton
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

private enum class AdminTab(val label: String, val icon: ImageVector) {
    OVERVIEW("Overview", Icons.Rounded.Analytics),
    USERS("Users", Icons.Rounded.Group),
    GAMES("Games", Icons.Rounded.SportsEsports),
    TICKETS("Tickets", Icons.Rounded.SupportAgent),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

@Composable
fun AdminDashboardScreen(
    users: List<UserProfile>,
    games: List<GameConfig>,
    allHistory: List<GameRound>,
    tickets: List<SupportTicket>,
    adminLogs: List<AdminLog>,
    platformSettings: PlatformSettings,
    onBack: () -> Unit,
    onToggleUserStatus: (UserProfile) -> Unit,
    onGrantTokens: (UserProfile, Long) -> Unit,
    onResetTokens: (UserProfile) -> Unit,
    onSeedDefaultGames: () -> Unit,
    onCreateGameConfig: (GameConfig) -> Unit,
    onSaveGameConfig: (GameConfig) -> Unit,
    onSavePlatformSettings: (PlatformSettings) -> Unit,
    onResolveTicket: (String, String) -> Unit
) {
    BackHandler(onBack = onBack)
    var activeTab by remember { mutableStateOf(AdminTab.OVERVIEW) }
    var searchQuery by remember { mutableStateOf("") }
    var inspectingUser by remember { mutableStateOf<UserProfile?>(null) }
    var replyTarget by remember { mutableStateOf<SupportTicket?>(null) }
    var showAddGameDialog by remember { mutableStateOf(false) }
    var editingGame by remember { mutableStateOf<GameConfig?>(null) }

    val logDateFormat = remember { SimpleDateFormat("MMM d, HH:mm", Locale.US) }

    val filteredUsers = remember(users, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) users
        else users.filter { u ->
            u.displayName.lowercase(Locale.US).contains(q) ||
                u.email.lowercase(Locale.US).contains(q) ||
                u.userId.lowercase(Locale.US).contains(q)
        }
    }

    val openTickets = remember(tickets) { tickets.count { it.status == TicketStatus.OPEN.name } }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wideSidebar = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            // Responsive Sidebar for tablets / wide screens
            if (wideSidebar) {
                Column(
                    modifier = Modifier
                        .width(176.dp)
                        .fillMaxHeight()
                        .background(VeloraSurface)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = VeloraTextPrimary)
                        }
                        Text("ADMIN", style = MaterialTheme.typography.titleMedium, color = VeloraOrchid)
                    }
                    AdminTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { activeTab = tab }
                                .testTag("admin_tab_${tab.name.lowercase(Locale.US)}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) VeloraViolet else VeloraSurfaceElevated,
                            border = BorderStroke(1.dp, if (selected) VeloraOrchid else VeloraBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(tab.icon, contentDescription = null, tint = if (selected) VeloraTextPrimary else VeloraLavender, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (tab == AdminTab.TICKETS && openTickets > 0) "${tab.label} ($openTickets)" else tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) VeloraTextPrimary else VeloraTextSecondary
                                )
                            }
                        }
                    }
                }
                VerticalDivider(color = VeloraBorder)
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!wideSidebar) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = VeloraTextPrimary)
                            }
                            Column {
                                Text("ADMIN CONSOLE", style = MaterialTheme.typography.headlineLarge, color = VeloraTextPrimary)
                                Text("Live analytics, users, catalog & security logs", style = MaterialTheme.typography.bodyMedium, color = VeloraOrchid)
                            }
                        }
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AdminTab.entries) { tab ->
                                val selected = activeTab == tab
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { activeTab = tab }
                                        .testTag("admin_tab_${tab.name.lowercase(Locale.US)}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) VeloraViolet else VeloraSurface,
                                    border = BorderStroke(1.dp, if (selected) VeloraOrchid else VeloraBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(tab.icon, contentDescription = null, tint = if (selected) VeloraTextPrimary else VeloraLavender, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = if (tab == AdminTab.TICKETS && openTickets > 0) "${tab.label} ($openTickets)" else tab.label,
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                            color = if (selected) VeloraTextPrimary else VeloraTextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "adminTabTransition"
                    ) { tab ->
                        when (tab) {
                            AdminTab.OVERVIEW -> AdminOverviewContent(
                                users = users,
                                allHistory = allHistory,
                                onInspectUser = { inspectingUser = it }
                            )

                            AdminTab.USERS -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text("Search name, email, or UID...") },
                                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = VeloraLavender) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("admin_user_search_input")
                                )
                                if (filteredUsers.isEmpty()) {
                                    GlassCard(contentPadding = 20.dp) {
                                        Text("No users match your search.", style = MaterialTheme.typography.bodyMedium, color = VeloraTextSecondary)
                                    }
                                } else {
                                    filteredUsers.forEach { user ->
                                        AdminUserRow(
                                            user = user,
                                            onInspect = { inspectingUser = user },
                                            onGrant = { onGrantTokens(user, 5_000L) },
                                            onReset = { onResetTokens(user) },
                                            onToggleStatus = { onToggleUserStatus(user) }
                                        )
                                    }
                                }
                            }

                            AdminTab.GAMES -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NeonActionButton(
                                        text = "+ ADD GAME",
                                        modifier = Modifier.weight(1f),
                                        testTag = "admin_add_game_button",
                                        onClick = { showAddGameDialog = true }
                                    )
                                    OutlinedButton(
                                        onClick = onSeedDefaultGames,
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, VeloraLavender.copy(alpha = 0.6f)),
                                        modifier = Modifier.height(52.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, null, tint = VeloraLavender, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Sync 6", color = VeloraLavender)
                                    }
                                }
                                games.forEach { cfg ->
                                    GlassCard(contentPadding = 12.dp) {
                                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            if (cfg.thumbnailUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = cfg.thumbnailUrl,
                                                    contentDescription = cfg.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(VeloraSurfaceElevated)
                                                )
                                                Spacer(Modifier.width(10.dp))
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(cfg.title, style = MaterialTheme.typography.titleMedium, color = VeloraTextPrimary)
                                                Text(
                                                    "${cfg.category} • Max ${formatTokens(cfg.maxPlay)} • ${cfg.badge.ifBlank { "STD" }}",
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                                    color = VeloraTextMuted
                                                )
                                            }
                                            IconButton(onClick = { editingGame = cfg }) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Edit game", tint = VeloraLavender)
                                            }
                                            Switch(
                                                checked = cfg.enabled,
                                                onCheckedChange = { enabled -> onSaveGameConfig(cfg.copy(enabled = enabled)) },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = VeloraVoid,
                                                    checkedTrackColor = VeloraPurple,
                                                    uncheckedTrackColor = VeloraSurfaceElevated
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            AdminTab.TICKETS -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (tickets.isEmpty()) {
                                    GlassCard(contentPadding = 24.dp) {
                                        Text("No support tickets submitted yet.", style = MaterialTheme.typography.bodyMedium, color = VeloraTextSecondary)
                                    }
                                } else {
                                    tickets.forEach { t ->
                                        val resolved = t.status == TicketStatus.RESOLVED.name
                                        GlassCard(contentPadding = 14.dp) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                    Text(t.subject, style = MaterialTheme.typography.titleMedium, color = VeloraTextPrimary)
                                                    Text(
                                                        t.status,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = if (resolved) VeloraWin else VeloraGold
                                                    )
                                                }
                                                Text(t.message, style = MaterialTheme.typography.bodyMedium, color = VeloraTextSecondary)
                                                if (t.adminReply.isNotBlank()) {
                                                    Text("Reply: ${t.adminReply}", style = MaterialTheme.typography.bodyMedium, color = VeloraWin)
                                                } else {
                                                    OutlinedButton(
                                                        onClick = { replyTarget = t },
                                                        shape = RoundedCornerShape(12.dp),
                                                        border = BorderStroke(1.dp, VeloraOrchid)
                                                    ) {
                                                        Text("Reply & Resolve", color = VeloraOrchid)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            AdminTab.SETTINGS -> AdminSettingsAndLogsContent(
                                platformSettings = platformSettings,
                                adminLogs = adminLogs,
                                logDateFormat = logDateFormat,
                                onSaveSettings = onSavePlatformSettings
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(14.dp)) }
            }
        }
    }

    inspectingUser?.let { target ->
        val userRounds = remember(allHistory, target.userId) {
            allHistory.filter { it.userId == target.userId }
        }
        UserInspectorDialog(
            user = target,
            userRounds = userRounds,
            onDismiss = { inspectingUser = null }
        )
    }

    replyTarget?.let { target ->
        ResolveTicketDialog(
            ticket = target,
            onResolve = { reply ->
                onResolveTicket(target.id, reply)
                replyTarget = null
            },
            onDismiss = { replyTarget = null }
        )
    }

    if (showAddGameDialog || editingGame != null) {
        GameEditorDialog(
            existingGame = editingGame,
            nextSortOrder = (games.maxOfOrNull { it.sortOrder } ?: -1L) + 1L,
            onSave = { cfg, isNew ->
                if (isNew) onCreateGameConfig(cfg) else onSaveGameConfig(cfg)
                showAddGameDialog = false
                editingGame = null
            },
            onDismiss = {
                showAddGameDialog = false
                editingGame = null
            }
        )
    }
}

@Composable
private fun AdminUserRow(
    user: UserProfile,
    onInspect: () -> Unit,
    onGrant: () -> Unit,
    onReset: () -> Unit,
    onToggleStatus: () -> Unit
) {
    val isSuspended = user.status == AccountStatus.SUSPENDED.name
    GlassCard(contentPadding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onInspect),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(user.displayName, style = MaterialTheme.typography.titleMedium, color = VeloraTextPrimary)
                    Text(user.email.ifBlank { user.userId }, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp), color = VeloraTextMuted)
                    Text("${formatTokens(user.tokens)} TKN • ${user.totalRounds} rounds (${user.totalWins} W)", style = MaterialTheme.typography.labelSmall, color = VeloraLavender)
                }
                Surface(shape = RoundedCornerShape(50.dp), color = if (isSuspended) VeloraLossSoft else VeloraWinSoft) {
                    Text(
                        user.status,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isSuspended) VeloraLoss else VeloraWin,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onInspect,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, VeloraPurple.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                    modifier = Modifier.weight(0.95f)
                ) {
                    Icon(Icons.Rounded.Visibility, null, tint = VeloraOrchid, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("View", style = MaterialTheme.typography.labelSmall, color = VeloraOrchid)
                }
                OutlinedButton(
                    onClick = onGrant,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, VeloraGold.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                    modifier = Modifier.weight(0.95f)
                ) {
                    Icon(Icons.Rounded.CardGiftcard, null, tint = VeloraGold, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("+5K", style = MaterialTheme.typography.labelSmall, color = VeloraGold)
                }
                OutlinedButton(
                    onClick = onReset,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, VeloraLavender.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                    modifier = Modifier.weight(0.95f)
                ) {
                    Icon(Icons.Rounded.Refresh, null, tint = VeloraLavender, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Reset", style = MaterialTheme.typography.labelSmall, color = VeloraLavender)
                }
                OutlinedButton(
                    onClick = onToggleStatus,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, (if (isSuspended) VeloraWin else VeloraLoss).copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1.05f)
                ) {
                    Icon(
                        if (isSuspended) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                        null,
                        tint = if (isSuspended) VeloraWin else VeloraLoss,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(if (isSuspended) "Active" else "Ban", style = MaterialTheme.typography.labelSmall, color = if (isSuspended) VeloraWin else VeloraLoss)
                }
            }
        }
    }
}

@Composable
private fun AdminSettingsAndLogsContent(
    platformSettings: PlatformSettings,
    adminLogs: List<AdminLog>,
    logDateFormat: SimpleDateFormat,
    onSaveSettings: (PlatformSettings) -> Unit
) {
    var siteTitle by remember(platformSettings.siteTitle) { mutableStateOf(platformSettings.siteTitle) }
    var announcement by remember(platformSettings.announcement) { mutableStateOf(platformSettings.announcement) }
    var announcementEnabled by remember(platformSettings.announcementEnabled) { mutableStateOf(platformSettings.announcementEnabled) }
    var maintenanceMode by remember(platformSettings.maintenanceMode) { mutableStateOf(platformSettings.maintenanceMode) }
    var maintenanceMsg by remember(platformSettings.maintenanceMessage) { mutableStateOf(platformSettings.maintenanceMessage) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Platform Settings Card
        GlassCard(borderColor = VeloraPurple.copy(alpha = 0.45f), contentPadding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("PLATFORM SETTINGS", style = MaterialTheme.typography.labelSmall, color = VeloraTextMuted)
                OutlinedTextField(
                    value = siteTitle,
                    onValueChange = { if (it.length <= 40) siteTitle = it },
                    label = { Text("Site Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Live Announcement Banner", style = MaterialTheme.typography.titleSmall, color = VeloraTextPrimary)
                        Text("Display a notice at the top of the Lounge", style = MaterialTheme.typography.bodySmall, color = VeloraTextSecondary)
                    }
                    Switch(
                        checked = announcementEnabled,
                        onCheckedChange = { announcementEnabled = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = VeloraVoid, checkedTrackColor = VeloraPurple, uncheckedTrackColor = VeloraSurfaceElevated)
                    )
                }
                OutlinedTextField(
                    value = announcement,
                    onValueChange = { if (it.length <= 240) announcement = it },
                    label = { Text("Announcement Message") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Maintenance Mode", style = MaterialTheme.typography.titleSmall, color = if (maintenanceMode) VeloraLoss else VeloraTextPrimary)
                        Text("Show maintenance notice and pause non-admin play", style = MaterialTheme.typography.bodySmall, color = VeloraTextSecondary)
                    }
                    Switch(
                        checked = maintenanceMode,
                        onCheckedChange = { maintenanceMode = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = VeloraVoid, checkedTrackColor = VeloraLoss, uncheckedTrackColor = VeloraSurfaceElevated)
                    )
                }
                OutlinedTextField(
                    value = maintenanceMsg,
                    onValueChange = { if (it.length <= 240) maintenanceMsg = it },
                    label = { Text("Maintenance Message") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                NeonActionButton(
                    text = "SAVE PLATFORM SETTINGS",
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "admin_save_settings_button",
                    onClick = {
                        onSaveSettings(
                            platformSettings.copy(
                                siteTitle = siteTitle.trim().ifBlank { "VELORA" },
                                announcement = announcement.trim(),
                                announcementEnabled = announcementEnabled,
                                maintenanceMode = maintenanceMode,
                                maintenanceMessage = maintenanceMsg.trim().ifBlank { "Scheduled upgrade in progress." }
                            )
                        )
                    }
                )
            }
        }

        // Security & Audit Logs Feed
        Text("SECURITY & AUDIT LOGS (${adminLogs.size})", style = MaterialTheme.typography.labelSmall, color = VeloraTextMuted)
        if (adminLogs.isEmpty()) {
            GlassCard(contentPadding = 20.dp) {
                Text("No admin audit entries recorded yet.", style = MaterialTheme.typography.bodyMedium, color = VeloraTextSecondary)
            }
        } else {
            adminLogs.forEach { log ->
                val action = AdminAction.fromRaw(log.action)
                val ts = log.createdAt?.toDate()?.let { logDateFormat.format(it) } ?: "Just now"
                GlassCard(contentPadding = 14.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(action.label, style = MaterialTheme.typography.labelLarge, color = VeloraOrchid)
                            Text(ts, style = MaterialTheme.typography.labelSmall, color = VeloraTextMuted)
                        }
                        Text(log.details, style = MaterialTheme.typography.bodyMedium, color = VeloraTextPrimary)
                        Text(
                            "By ${log.adminEmail.ifBlank { log.adminUid.take(12) }} • Target ${log.targetId.take(18)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = VeloraTextMuted
                        )
                    }
                }
            }
        }
    }
}

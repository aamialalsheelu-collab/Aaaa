package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.DAILY_REFILL_COOLDOWN_MS
import com.example.data.DAILY_REFILL_TOKENS
import com.example.data.GameConfig
import com.example.data.GameRound
import com.example.data.GameType
import com.example.data.PlatformSettings
import com.example.data.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.VeloraBrandHeader
import com.example.ui.components.formatMultiplier
import com.example.ui.components.formatTokens
import com.example.ui.theme.VeloraBorder
import com.example.ui.theme.VeloraCyan
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraLavender
import com.example.ui.theme.VeloraLoss
import com.example.ui.theme.VeloraLossSoft
import com.example.ui.theme.VeloraObsidian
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
import java.util.Locale

@Composable
fun HomeLoungeScreen(
    profile: UserProfile,
    games: List<GameConfig>,
    history: List<GameRound>,
    rankPosition: Int?,
    notificationCount: Int,
    platformSettings: PlatformSettings = PlatformSettings(),
    isAdmin: Boolean = false,
    onOpenNotifications: () -> Unit,
    onOpenAiCoach: () -> Unit,
    onOpenGame: (GameType) -> Unit,
    onClaimDailyBonus: () -> Unit,
    onOpenLeaderboard: () -> Unit
) {
    val categories = listOf("All", "Originals", "Slots", "Table")
    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }

    val cleanQuery = searchQuery.trim()
    val isSearching = cleanQuery.isNotEmpty()

    val filteredGames = remember(games, selectedCategory, cleanQuery) {
        games.filter { cfg ->
            val catMatch = selectedCategory == "All" || cfg.category.equals(selectedCategory, ignoreCase = true)
            val queryMatch = cleanQuery.isEmpty() ||
                cfg.title.contains(cleanQuery, ignoreCase = true) ||
                cfg.category.contains(cleanQuery, ignoreCase = true) ||
                cfg.tagline.contains(cleanQuery, ignoreCase = true)
            catMatch && queryMatch
        }
    }

    val featuredGames = remember(games) {
        games.filter { cfg ->
            cfg.enabled && cfg.badge.uppercase(Locale.US) in setOf("HOT", "LIVE", "NEW", "VIP")
        }.ifEmpty { games.take(3) }
    }

    val playCounts = remember(history) {
        history.groupingBy { it.gameType }.eachCount()
    }

    val popularGames = remember(games, playCounts) {
        games.sortedWith(
            compareByDescending<GameConfig> { playCounts[it.gameId] ?: 0 }
                .thenBy { it.sortOrder }
        ).take(4)
    }

    val recentlyPlayed = remember(games, history) {
        history.map { it.gameType }
            .distinct()
            .take(4)
            .mapNotNull { id -> games.firstOrNull { it.gameId == id } }
    }

    val lastClaimMs = profile.lastDailyClaimAt?.toDate()?.time ?: 0L
    val bonusReady = lastClaimMs == 0L || (System.currentTimeMillis() - lastClaimMs) >= DAILY_REFILL_COOLDOWN_MS
    val winRate = if (profile.totalRounds > 0) (profile.totalWins * 100.0 / profile.totalRounds) else 0.0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            VeloraBrandHeader(
                tokens = profile.tokens,
                notificationCount = notificationCount,
                onNotificationsClick = onOpenNotifications,
                onBonusClick = onClaimDailyBonus
            )
        }

        if (platformSettings.maintenanceMode) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("maintenance_mode_banner"),
                    shape = RoundedCornerShape(16.dp),
                    color = VeloraLossSoft,
                    border = BorderStroke(1.dp, VeloraLoss.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(VeloraLoss.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Construction,
                                contentDescription = "Maintenance mode active",
                                tint = VeloraLoss,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isAdmin) "Maintenance Mode Active (Admin Access)" else "Maintenance Mode Active",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = VeloraTextPrimary
                            )
                            Text(
                                text = platformSettings.maintenanceMessage.ifBlank {
                                    "Scheduled upgrade in progress. Please check back shortly."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = VeloraTextSecondary
                            )
                        }
                    }
                }
            }
        }

        if (platformSettings.announcementEnabled && platformSettings.announcement.isNotBlank()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("platform_announcement_banner"),
                    shape = RoundedCornerShape(16.dp),
                    color = VeloraSurfaceElevated,
                    border = BorderStroke(1.dp, VeloraOrchid.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(VeloraViolet.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = "Platform announcement",
                                tint = VeloraOrchid,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${platformSettings.siteTitle.ifBlank { "VELORA" }.uppercase(Locale.US)} ANNOUNCEMENT",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    letterSpacing = 1.2.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = VeloraOrchid
                            )
                            Text(
                                text = platformSettings.announcement,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                color = VeloraTextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Search bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { if (it.length <= 40) searchQuery = it },
                placeholder = { Text("Search games, categories...", color = VeloraTextMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = VeloraLavender) },
                trailingIcon = {
                    if (isSearching) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = VeloraTextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = VeloraSurface,
                    unfocusedContainerColor = VeloraSurface,
                    focusedBorderColor = VeloraPurple,
                    unfocusedBorderColor = VeloraBorder,
                    focusedTextColor = VeloraTextPrimary,
                    unfocusedTextColor = VeloraTextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_search_input")
            )
        }

        if (!isSearching) {
            // Hero Banner featuring generated lounge artwork
            item {
                val heroBlocked = platformSettings.maintenanceMode && !isAdmin
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(enabled = !heroBlocked) { onOpenGame(GameType.CRASH) },
                    shape = RoundedCornerShape(24.dp),
                    color = VeloraSurface,
                    border = BorderStroke(1.dp, VeloraPurple.copy(alpha = 0.55f))
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_velora),
                            contentDescription = "Featured VELORA lounge banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            VeloraVoid.copy(alpha = 0.94f),
                                            VeloraObsidian.copy(alpha = 0.72f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(20.dp)
                                .fillMaxWidth(0.74f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = VeloraViolet.copy(alpha = 0.85f)
                            ) {
                                Text(
                                    text = "WELCOME BACK, ${profile.displayName.uppercase(Locale.US).take(14)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = VeloraTextPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "Play Originals.\nRule the Crown.",
                                style = MaterialTheme.typography.headlineLarge.copy(lineHeight = 28.sp),
                                color = VeloraTextPrimary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val heroBlocked = platformSettings.maintenanceMode && !isAdmin
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (heroBlocked) VeloraTextMuted else VeloraPurple,
                                    modifier = Modifier.clickable(enabled = !heroBlocked) { onOpenGame(GameType.CRASH) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, null, tint = VeloraVoid, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            if (heroBlocked) "In Maintenance" else "Play Nova Crash",
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                            color = VeloraVoid
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Daily Free Refill Banner (when ready)
            if (bonusReady) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onClaimDailyBonus)
                            .testTag("claim_daily_bonus_card"),
                        shape = RoundedCornerShape(18.dp),
                        color = VeloraSurfaceElevated,
                        border = BorderStroke(1.dp, VeloraGold.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(VeloraGold.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.CardGiftcard, null, tint = VeloraGold)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Daily Free Token Drop Ready", style = MaterialTheme.typography.titleMedium, color = VeloraTextPrimary)
                                Text(
                                    "Tap to claim +${formatTokens(DAILY_REFILL_TOKENS)} free-play tokens",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VeloraTextSecondary
                                )
                            }
                            Surface(shape = RoundedCornerShape(10.dp), color = VeloraGold) {
                                Text(
                                    "CLAIM",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = VeloraVoid,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Compact dashboard stats strip
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickStatCard("WIN RATE", String.format(Locale.US, "%.0f%%", winRate), VeloraWin, Icons.Rounded.TrendingUp, Modifier.weight(1f))
                    QuickStatCard("BEST MULT", formatMultiplier(profile.bestMultiplier), VeloraOrchid, Icons.Rounded.AutoAwesome, Modifier.weight(1f))
                    QuickStatCard(
                        "RANK",
                        rankPosition?.let { "#$it" } ?: "—",
                        VeloraGold,
                        Icons.Rounded.EmojiEvents,
                        Modifier.weight(1f).clickable(onClick = onOpenLeaderboard)
                    )
                }
            }

            // AI Strategy Coach Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenAiCoach)
                        .testTag("open_ai_coach_home_card"),
                    shape = RoundedCornerShape(18.dp),
                    color = VeloraSurfaceElevated,
                    border = BorderStroke(1.dp, VeloraOrchid.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.linearGradient(listOf(VeloraViolet, VeloraOrchid))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = VeloraVoid, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("AI Strategy Coach", style = MaterialTheme.typography.titleMedium, color = VeloraTextPrimary)
                            Text("Ask odds, Mines tips & live stat insights", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = VeloraTextSecondary)
                        }
                        Surface(shape = RoundedCornerShape(10.dp), color = VeloraPurple.copy(alpha = 0.2f)) {
                            Text(
                                "ASK",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = VeloraOrchid,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Featured Games horizontal strip
            if (featuredGames.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionLabel("FEATURED GAMES")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(featuredGames, key = { "feat_${it.gameId}" }) { cfg ->
                                val knownType = GameType.entries.firstOrNull { it.name == cfg.gameId }
                                GameLoungeCard(
                                    config = cfg,
                                    maintenanceLocked = platformSettings.maintenanceMode && !isAdmin,
                                    modifier = Modifier.width(176.dp),
                                    onClick = { if (knownType != null) onOpenGame(knownType) }
                                )
                            }
                        }
                    }
                }
            }

            // Recently Played strip (only shown when user has real Firestore history)
            if (recentlyPlayed.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionLabel("RECENTLY PLAYED")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(recentlyPlayed, key = { "recent_${it.gameId}" }) { cfg ->
                                val knownType = GameType.entries.firstOrNull { it.name == cfg.gameId }
                                val count = playCounts[cfg.gameId] ?: 0
                                val canLaunch = cfg.enabled && knownType != null && !(platformSettings.maintenanceMode && !isAdmin)
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = canLaunch) { if (knownType != null) onOpenGame(knownType) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = VeloraSurface,
                                    border = BorderStroke(1.dp, VeloraPurple.copy(alpha = 0.4f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, null, tint = VeloraOrchid, modifier = Modifier.size(16.dp))
                                        Column {
                                            Text(
                                                cfg.title.ifBlank { knownType?.label ?: cfg.gameId },
                                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                                color = VeloraTextPrimary
                                            )
                                            Text("$count ${if (count == 1) "round" else "rounds"}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = VeloraTextMuted)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Popular Games strip (ranked by real user history count, falls back to catalog order)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.LocalFireDepartment, null, tint = VeloraGold, modifier = Modifier.size(14.dp))
                        SectionLabel("POPULAR IN LOUNGE")
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(popularGames, key = { "pop_${it.gameId}" }) { cfg ->
                            val knownType = GameType.entries.firstOrNull { it.name == cfg.gameId }
                            val count = playCounts[cfg.gameId] ?: 0
                            val canLaunch = cfg.enabled && knownType != null && !(platformSettings.maintenanceMode && !isAdmin)
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(enabled = canLaunch) { if (knownType != null) onOpenGame(knownType) },
                                shape = RoundedCornerShape(14.dp),
                                color = VeloraSurfaceElevated,
                                border = BorderStroke(1.dp, VeloraBorder)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    Text(
                                        cfg.title.ifBlank { knownType?.label ?: cfg.gameId },
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                        color = VeloraTextPrimary
                                    )
                                    Text(
                                        text = when {
                                            knownType == null -> "${cfg.category} • Coming soon"
                                            count > 0 -> "${cfg.category} • $count played"
                                            else -> cfg.category
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = VeloraLavender
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Category Filter Pills
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel(if (isSearching) "SEARCH RESULTS (${filteredGames.size})" else "ALL GAMES")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { cat ->
                        val selected = selectedCategory == cat
                        val bg by animateColorAsState(if (selected) VeloraViolet else VeloraSurface, tween(180), label = "catBg")
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50.dp))
                                .clickable { selectedCategory = cat },
                            shape = RoundedCornerShape(50.dp),
                            color = bg,
                            border = BorderStroke(1.dp, if (selected) VeloraOrchid else VeloraBorder)
                        ) {
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                color = if (selected) VeloraTextPrimary else VeloraTextSecondary,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        if (filteredGames.isEmpty()) {
            item {
                GlassCard(contentPadding = 24.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Search, null, tint = VeloraLavender, modifier = Modifier.size(32.dp))
                        Text("No matching games found", style = MaterialTheme.typography.titleMedium, color = VeloraTextPrimary)
                        Text("Try clearing your search or choosing another category.", style = MaterialTheme.typography.bodyMedium, color = VeloraTextSecondary)
                    }
                }
            }
        } else {
            val rows = filteredGames.chunked(2)
            items(rows) { rowGames ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rowGames.forEach { cfg ->
                        val knownType = GameType.entries.firstOrNull { it.name == cfg.gameId }
                        GameLoungeCard(
                            config = cfg,
                            maintenanceLocked = platformSettings.maintenanceMode && !isAdmin,
                            modifier = Modifier.weight(1f),
                            onClick = { if (knownType != null) onOpenGame(knownType) }
                        )
                    }
                    if (rowGames.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
        color = VeloraTextMuted
    )
}

@Composable
private fun QuickStatCard(
    label: String,
    value: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier, contentPadding = 12.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = VeloraTextMuted)
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                color = VeloraTextPrimary
            )
        }
    }
}

@Composable
private fun GameLoungeCard(
    config: GameConfig,
    modifier: Modifier = Modifier,
    maintenanceLocked: Boolean = false,
    onClick: () -> Unit
) {
    val knownType = GameType.entries.firstOrNull { it.name == config.gameId }
    val isPlayable = config.enabled && knownType != null && !maintenanceLocked
    val imageRes = when (knownType) {
        GameType.DICE -> R.drawable.img_game_dice
        GameType.CRASH -> R.drawable.img_game_crash
        GameType.SLOTS -> R.drawable.img_game_slots
        else -> null
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .alpha(if (isPlayable) 1f else 0.58f)
            .clickable(enabled = isPlayable, onClick = onClick)
            .testTag("game_card_${config.gameId.lowercase(Locale.US)}"),
        shape = RoundedCornerShape(20.dp),
        color = VeloraSurface,
        border = BorderStroke(1.dp, VeloraBorder)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(108.dp)) {
                if (imageRes != null) {
                    Image(
                        painter = painterResource(id = imageRes),
                        contentDescription = config.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    CustomTableCardArt(type = knownType, modifier = Modifier.fillMaxSize())
                }
                if (config.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = config.thumbnailUrl,
                        contentDescription = config.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, VeloraSurface.copy(alpha = 0.85f)))
                        )
                )
                val badgeText = when {
                    !config.enabled -> "PAUSED"
                    maintenanceLocked -> "HOLD"
                    knownType == null -> "SOON"
                    else -> config.badge
                }
                if (badgeText.isNotBlank()) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                        shape = RoundedCornerShape(50.dp),
                        color = when {
                            !config.enabled || maintenanceLocked -> VeloraLoss
                            knownType == null -> VeloraTextMuted
                            else -> VeloraViolet.copy(alpha = 0.92f)
                        }
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = VeloraTextPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = config.title.ifBlank { knownType?.label ?: config.gameId },
                    style = MaterialTheme.typography.titleMedium,
                    color = VeloraTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = config.tagline,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp, lineHeight = 14.sp),
                    color = VeloraTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CustomTableCardArt(type: GameType?, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(
            Brush.linearGradient(listOf(Color(0xFF140A29), Color(0xFF281252), Color(0xFF0D081B)))
        ),
        contentAlignment = Alignment.Center
    ) {
        when (type) {
            GameType.BLACKJACK -> {
                Row(horizontalArrangement = Arrangement.spacedBy((-14).dp)) {
                    Surface(
                        modifier = Modifier.size(width = 48.dp, height = 66.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF19122E),
                        border = BorderStroke(1.5.dp, VeloraLavender)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("A♠", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = VeloraTextPrimary)
                        }
                    }
                    Surface(
                        modifier = Modifier.padding(top = 10.dp).size(width = 48.dp, height = 66.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = VeloraViolet,
                        border = BorderStroke(1.5.dp, VeloraOrchid)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("K♥", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = VeloraTextPrimary)
                        }
                    }
                }
            }
            GameType.MINES -> {
                Canvas(modifier = Modifier.size(78.dp)) {
                    val grid = 4
                    val gap = 5.dp.toPx()
                    val tile = (size.minDimension - gap * (grid - 1)) / grid
                    val gemCells = setOf(1, 5, 10, 14)
                    val mineCell = 6
                    for (r in 0 until grid) {
                        for (c in 0 until grid) {
                            val idx = r * grid + c
                            val col = when {
                                idx == mineCell -> VeloraLoss
                                idx in gemCells -> VeloraCyan
                                else -> Color(0xFF2A1B4E)
                            }
                            drawRoundRect(
                                color = col,
                                topLeft = Offset(c * (tile + gap), r * (tile + gap)),
                                size = Size(tile, tile),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                    }
                }
            }
            GameType.ROULETTE -> {
                Canvas(modifier = Modifier.size(78.dp)) {
                    val slices = 12
                    val sweep = 360f / slices
                    for (i in 0 until slices) {
                        val col = when {
                            i == 0 -> VeloraWin
                            i % 2 == 0 -> VeloraLoss
                            else -> Color(0xFF1F163B)
                        }
                        drawArc(
                            color = col,
                            startAngle = i * sweep,
                            sweepAngle = sweep,
                            useCenter = true,
                            topLeft = Offset.Zero,
                            size = Size(size.width, size.height)
                        )
                    }
                    drawCircle(VeloraObsidian, radius = size.minDimension * 0.28f)
                    drawCircle(VeloraOrchid, radius = size.minDimension * 0.49f, style = Stroke(width = 3.dp.toPx()))
                    drawCircle(VeloraGold, radius = 4.dp.toPx(), center = Offset(size.width / 2f, 5.dp.toPx()))
                }
            }
            else -> {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = VeloraOrchid.copy(alpha = 0.85f),
                    modifier = Modifier.size(44.dp)
                )
            }
        }
    }
}

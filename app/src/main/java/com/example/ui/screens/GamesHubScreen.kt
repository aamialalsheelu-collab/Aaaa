package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.GameConfig
import com.example.data.GameRound
import com.example.data.GameType
import com.example.data.PlatformSettings
import com.example.ui.components.GlassCard
import com.example.ui.theme.VeloraBorder
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraLavender
import com.example.ui.theme.VeloraLoss
import com.example.ui.theme.VeloraOrchid
import com.example.ui.theme.VeloraPurple
import com.example.ui.theme.VeloraSurface
import com.example.ui.theme.VeloraSurfaceElevated
import com.example.ui.theme.VeloraTextMuted
import com.example.ui.theme.VeloraTextPrimary
import com.example.ui.theme.VeloraTextSecondary
import com.example.ui.theme.VeloraViolet
import com.example.ui.theme.VeloraVoid
import java.util.Locale

@Composable
fun GamesHubScreen(
    games: List<GameConfig>,
    history: List<GameRound>,
    platformSettings: PlatformSettings,
    isAdmin: Boolean,
    onOpenGame: (GameType) -> Unit,
    onOpenLeaderboard: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }

    val categories = remember(games) {
        val dynamicCats = games.mapNotNull { it.category.trim().takeIf { c -> c.isNotEmpty() } }
            .distinct()
        listOf("All") + dynamicCats
    }

    val cleanQuery = searchQuery.trim()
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

    val playCounts = remember(history) {
        history.groupingBy { it.gameType }.eachCount()
    }
    val maintenanceLocked = platformSettings.maintenanceMode && !isAdmin

    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("games_hub_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("ARCADE GAMES", style = MaterialTheme.typography.headlineLarge, color = VeloraTextPrimary)
                    Text(
                        text = "${games.count { it.enabled }} playable originals • Free-to-play",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VeloraTextSecondary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VeloraSurfaceElevated,
                    border = BorderStroke(1.dp, VeloraGold.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenLeaderboard)
                        .testTag("games_hub_leaderboard_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = "View Leaderboard", tint = VeloraGold, modifier = Modifier.size(18.dp))
                        Text("Ranks", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp), color = VeloraGold)
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { if (it.length <= 40) searchQuery = it },
                placeholder = { Text("Find Dice, Crash, Mines, Slots...", color = VeloraTextMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = VeloraLavender) },
                trailingIcon = {
                    if (cleanQuery.isNotEmpty()) {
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
                modifier = Modifier.fillMaxWidth().testTag("games_hub_search_input")
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    val selected = selectedCategory == cat
                    val bg by animateColorAsState(if (selected) VeloraViolet else VeloraSurface, tween(180), label = "hubCatBg")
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
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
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
                        Icon(Icons.Rounded.SportsEsports, null, tint = VeloraLavender, modifier = Modifier.size(34.dp))
                        Text("No games match this filter", style = MaterialTheme.typography.titleMedium, color = VeloraTextPrimary)
                        Text("Try clearing the search bar or switching categories.", style = MaterialTheme.typography.bodyMedium, color = VeloraTextSecondary)
                    }
                }
            }
        } else {
            val rows = filteredGames.chunked(2)
            items(rows) { rowGames ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rowGames.forEach { cfg ->
                        val knownType = GameType.entries.firstOrNull { it.name == cfg.gameId }
                        val played = playCounts[cfg.gameId] ?: 0
                        val playable = cfg.enabled && knownType != null && !maintenanceLocked
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .alpha(if (playable) 1f else 0.58f)
                                .clickable(enabled = playable) { if (knownType != null) onOpenGame(knownType) }
                                .testTag("hub_game_card_${cfg.gameId.lowercase(Locale.US)}"),
                            shape = RoundedCornerShape(20.dp),
                            color = VeloraSurface,
                            border = BorderStroke(1.dp, VeloraBorder)
                        ) {
                            Column {
                                Box(modifier = Modifier.fillMaxWidth().height(114.dp)) {
                                    val localRes = when (knownType) {
                                        GameType.DICE -> R.drawable.img_game_dice
                                        GameType.CRASH -> R.drawable.img_game_crash
                                        GameType.SLOTS -> R.drawable.img_game_slots
                                        else -> null
                                    }
                                    if (localRes != null) {
                                        Image(
                                            painter = painterResource(id = localRes),
                                            contentDescription = cfg.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(Color(0xFF1A0D36), Color(0xFF331569), Color(0xFF0D081B))
                                                    )
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.AutoAwesome, null, tint = VeloraOrchid, modifier = Modifier.size(36.dp))
                                        }
                                    }
                                    if (cfg.thumbnailUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = cfg.thumbnailUrl,
                                            contentDescription = cfg.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.verticalGradient(listOf(Color.Transparent, VeloraSurface.copy(alpha = 0.85f))))
                                    )
                                    val badge = when {
                                        !cfg.enabled -> "PAUSED"
                                        maintenanceLocked -> "HOLD"
                                        knownType == null -> "SOON"
                                        else -> cfg.badge
                                    }
                                    if (badge.isNotBlank()) {
                                        Surface(
                                            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                                            shape = RoundedCornerShape(50.dp),
                                            color = if (!cfg.enabled || maintenanceLocked) VeloraLoss else VeloraViolet.copy(alpha = 0.92f)
                                        ) {
                                            Text(
                                                text = badge,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                color = VeloraTextPrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = cfg.title.ifBlank { knownType?.label ?: cfg.gameId },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = VeloraTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = cfg.tagline,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = VeloraTextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (played > 0) "$played played" else cfg.category,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = VeloraLavender
                                        )
                                        if (playable) {
                                            Surface(shape = RoundedCornerShape(8.dp), color = VeloraPurple) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = "Play ${cfg.title}",
                                                    tint = VeloraVoid,
                                                    modifier = Modifier.padding(4.dp).size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (rowGames.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        item { Spacer(Modifier.height(14.dp)) }
    }
}

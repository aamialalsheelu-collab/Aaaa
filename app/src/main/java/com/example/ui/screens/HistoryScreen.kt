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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameRound
import com.example.data.GameType
import com.example.data.RoundOutcome
import com.example.ui.components.GlassCard
import com.example.ui.components.formatMultiplier
import com.example.ui.components.formatTokens
import com.example.ui.theme.VeloraBorder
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
import com.example.ui.theme.VeloraWin
import com.example.ui.theme.VeloraWinSoft
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun HistoryScreen(rounds: List<GameRound>) {
    var filter by remember { mutableStateOf<GameType?>(null) }

    val filtered = remember(rounds, filter) {
        if (filter == null) rounds else rounds.filter { it.gameType == filter?.name }
    }
    val totalNet = remember(filtered) { filtered.sumOf { it.netDelta } }
    val wins = remember(filtered) { filtered.count { it.outcome == RoundOutcome.WIN.name } }
    val dateFormat = remember { SimpleDateFormat("MMM d, HH:mm", Locale.US) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("ROUND HISTORY", style = MaterialTheme.typography.headlineLarge, color = VeloraTextPrimary)
                Text(
                    "Immutable ledger of your recent free-to-play arcade sessions",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VeloraTextSecondary
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassCard(modifier = Modifier.weight(1f), contentPadding = 12.dp) {
                    Column {
                        Text("ROUNDS", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = VeloraTextMuted)
                        Text("${filtered.size}", style = MaterialTheme.typography.titleLarge, color = VeloraTextPrimary)
                    }
                }
                GlassCard(modifier = Modifier.weight(1f), contentPadding = 12.dp) {
                    Column {
                        Text("WINS", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = VeloraTextMuted)
                        Text("$wins", style = MaterialTheme.typography.titleLarge, color = VeloraWin)
                    }
                }
                GlassCard(modifier = Modifier.weight(1.3f), contentPadding = 12.dp) {
                    Column {
                        Text("NET DELTA", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = VeloraTextMuted)
                        Text(
                            text = (if (totalNet >= 0) "+" else "") + formatTokens(totalNet),
                            style = MaterialTheme.typography.titleLarge,
                            color = if (totalNet >= 0) VeloraWin else VeloraLoss
                        )
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChipPill("All", filter == null) { filter = null }
                }
                items(GameType.entries) { type ->
                    FilterChipPill(type.label.substringAfter(" "), filter == type) { filter = type }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                GlassCard(contentPadding = 28.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.History, null, tint = VeloraLavender, modifier = Modifier.size(40.dp))
                        Text("No Rounds Recorded", style = MaterialTheme.typography.titleLarge, color = VeloraTextPrimary)
                        Text(
                            "Jump into Dice, Crash, Mines, Slots, Royal 21, or Roulette to start building your history.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VeloraTextSecondary
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id.ifBlank { "${it.gameType}-${it.createdAt?.nanoseconds}" } }) { round ->
                val type = GameType.fromRaw(round.gameType)
                val outcome = RoundOutcome.fromRaw(round.outcome)
                val icon = when (type) {
                    GameType.DICE -> Icons.Rounded.Casino
                    GameType.CRASH -> Icons.Rounded.RocketLaunch
                    GameType.SLOTS -> Icons.Rounded.ViewCarousel
                    GameType.BLACKJACK -> Icons.Rounded.Style
                    GameType.ROULETTE -> Icons.Rounded.TrackChanges
                    GameType.MINES -> Icons.Rounded.GridOn
                }
                val accent = when (outcome) {
                    RoundOutcome.WIN -> VeloraWin
                    RoundOutcome.LOSS -> VeloraLoss
                    RoundOutcome.PUSH -> VeloraLavender
                }
                val badgeBg = when (outcome) {
                    RoundOutcome.WIN -> VeloraWinSoft
                    RoundOutcome.LOSS -> VeloraLossSoft
                    RoundOutcome.PUSH -> VeloraSurfaceElevated
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = VeloraSurface,
                    border = BorderStroke(1.dp, VeloraBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(badgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = type.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = VeloraTextPrimary
                            )
                            Text(
                                text = round.summary,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                color = VeloraTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val tsText = round.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Just now"
                            Text(
                                text = "Play ${formatTokens(round.playAmount)} • $tsText",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = VeloraTextMuted
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = (if (round.netDelta >= 0) "+" else "") + formatTokens(round.netDelta),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = accent
                            )
                            if (round.multiplier > 0.0) {
                                Text(
                                    text = formatMultiplier(round.multiplier),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VeloraOrchid
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
private fun FilterChipPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50.dp),
        color = if (selected) VeloraViolet else VeloraSurface,
        border = BorderStroke(1.dp, if (selected) VeloraOrchid else VeloraBorder)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
            color = if (selected) VeloraTextPrimary else VeloraTextSecondary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        )
    }
}

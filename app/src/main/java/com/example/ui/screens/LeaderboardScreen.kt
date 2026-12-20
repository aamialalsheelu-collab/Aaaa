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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.WorkspacePremium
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LeaderboardEntry
import com.example.ui.components.GlassCard
import com.example.ui.components.formatMultiplier
import com.example.ui.components.formatTokens
import com.example.ui.theme.VeloraBorder
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraLavender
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

private enum class RankSort(val label: String) {
    TOKENS("Tokens"),
    BEST_MULT("Best Mult"),
    WINS("Total Wins")
}

@Composable
fun LeaderboardScreen(
    entries: List<LeaderboardEntry>,
    currentUserId: String
) {
    var sort by remember { mutableStateOf(RankSort.TOKENS) }

    val sorted = remember(entries, sort) {
        when (sort) {
            RankSort.TOKENS -> entries.sortedByDescending { it.tokens }
            RankSort.BEST_MULT -> entries.sortedByDescending { it.bestMultiplier }
            RankSort.WINS -> entries.sortedByDescending { it.totalWins }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("ROYAL LEADERBOARD", style = MaterialTheme.typography.headlineLarge, color = VeloraTextPrimary)
                Text(
                    "Live global rankings across free-to-play arcade tokens",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VeloraTextSecondary
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RankSort.entries.forEach { option ->
                    val selected = sort == option
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50.dp))
                            .clickable { sort = option },
                        shape = RoundedCornerShape(50.dp),
                        color = if (selected) VeloraViolet else VeloraSurface,
                        border = BorderStroke(1.dp, if (selected) VeloraOrchid else VeloraBorder)
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                            color = if (selected) VeloraTextPrimary else VeloraTextSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        if (sorted.isEmpty()) {
            item {
                GlassCard(contentPadding = 28.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, null, tint = VeloraLavender, modifier = Modifier.size(40.dp))
                        Text("No Rankings Yet", style = MaterialTheme.typography.titleLarge, color = VeloraTextPrimary)
                        Text(
                            "Play any arcade game to claim your spot on the board.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VeloraTextSecondary
                        )
                    }
                }
            }
        } else {
            // Top 3 podium banner
            item {
                val top3 = sorted.take(3)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    top3.getOrNull(1)?.let { PodiumCard(it, 2, Color(0xFFC0C7D6), sort, Modifier.weight(1f)) }
                    top3.getOrNull(0)?.let { PodiumCard(it, 1, VeloraGold, sort, Modifier.weight(1.12f)) }
                    top3.getOrNull(2)?.let { PodiumCard(it, 3, VeloraOrchid, sort, Modifier.weight(1f)) }
                }
            }

            itemsIndexed(sorted) { index, entry ->
                val isMe = entry.userId == currentUserId
                val metric = when (sort) {
                    RankSort.TOKENS -> "${formatTokens(entry.tokens)} TKN"
                    RankSort.BEST_MULT -> formatMultiplier(entry.bestMultiplier)
                    RankSort.WINS -> "${entry.totalWins} wins"
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isMe) VeloraSurfaceElevated else VeloraSurface,
                    border = BorderStroke(
                        if (isMe) 1.5.dp else 1.dp,
                        if (isMe) VeloraPurple else VeloraBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    when (index) {
                                        0 -> VeloraGold
                                        1 -> Color(0xFFC0C7D6)
                                        2 -> VeloraOrchid
                                        else -> VeloraSurfaceElevated
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "#${index + 1}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (index < 3) VeloraVoid else VeloraLavender
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isMe) "${entry.displayName} (You)" else entry.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = VeloraTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${entry.totalRounds} rounds • Best ${formatMultiplier(entry.bestMultiplier)}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                color = VeloraTextMuted
                            )
                        }
                        Text(
                            text = metric,
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            color = if (index == 0) VeloraGold else VeloraWin
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
private fun PodiumCard(
    entry: LeaderboardEntry,
    rank: Int,
    accent: Color,
    sort: RankSort,
    modifier: Modifier = Modifier
) {
    val metric = when (sort) {
        RankSort.TOKENS -> formatTokens(entry.tokens)
        RankSort.BEST_MULT -> formatMultiplier(entry.bestMultiplier)
        RankSort.WINS -> "${entry.totalWins} W"
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = VeloraSurface,
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.7f))
    ) {
        Column(
            modifier = Modifier
                .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.16f), Color.Transparent)))
                .padding(horizontal = 10.dp, vertical = if (rank == 1) 18.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.Rounded.WorkspacePremium, null, tint = accent, modifier = Modifier.size(if (rank == 1) 28.dp else 22.dp))
            Text("#$rank", style = MaterialTheme.typography.labelSmall, color = accent)
            Text(
                text = entry.displayName,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = VeloraTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = metric,
                style = MaterialTheme.typography.labelMedium,
                color = accent
            )
        }
    }
}

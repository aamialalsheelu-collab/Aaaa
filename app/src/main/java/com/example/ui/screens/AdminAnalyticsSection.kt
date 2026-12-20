package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AccountStatus
import com.example.data.GameRound
import com.example.data.GameType
import com.example.data.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.components.formatTokens
import com.example.util.VeloraTelemetry
import com.example.ui.theme.VeloraBorder
import com.example.ui.theme.VeloraCyan
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraLavender
import com.example.ui.theme.VeloraLoss
import com.example.ui.theme.VeloraObsidian
import com.example.ui.theme.VeloraOrchid
import com.example.ui.theme.VeloraPurple
import com.example.ui.theme.VeloraSurfaceElevated
import com.example.ui.theme.VeloraTextMuted
import com.example.ui.theme.VeloraTextPrimary
import com.example.ui.theme.VeloraTextSecondary
import com.example.ui.theme.VeloraViolet
import com.example.ui.theme.VeloraWin
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private data class DailyBucket(val dayLabel: String, val rounds: Int, val wins: Int)

@Composable
internal fun AdminOverviewContent(
    users: List<UserProfile>,
    allHistory: List<GameRound>,
    onInspectUser: (UserProfile) -> Unit
) {
    val totalTokens = remember(users) { users.sumOf { it.tokens } }
    val totalRounds = remember(users, allHistory) { maxOf(users.sumOf { it.totalRounds }, allHistory.size.toLong()) }
    val activeUsers = remember(users) { users.count { it.status == AccountStatus.ACTIVE.name } }
    val suspendedUsers = remember(users) { users.count { it.status == AccountStatus.SUSPENDED.name } }

    // Real 7-day buckets computed purely from Firestore timestamps
    val dailyBuckets = remember(allHistory) {
        val dayKeyFmt = SimpleDateFormat("yyyyMMdd", Locale.US)
        val dayLabelFmt = SimpleDateFormat("EEE", Locale.US)
        val grouped = allHistory.groupBy { round ->
            round.createdAt?.toDate()?.let { dayKeyFmt.format(it) } ?: ""
        }
        val cal = Calendar.getInstance()
        (6 downTo 0).map { offset ->
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val key = dayKeyFmt.format(c.time)
            val rows = grouped[key].orEmpty()
            DailyBucket(
                dayLabel = dayLabelFmt.format(c.time),
                rounds = rows.size,
                wins = rows.count { it.outcome == "WIN" }
            )
        }
    }

    var selectedDayIndex by remember { mutableIntStateOf(6) }
    val selectedDay = dailyBuckets.getOrElse(selectedDayIndex) { dailyBuckets.last() }

    val gameStats = remember(allHistory) {
        GameType.entries.map { type ->
            val rows = allHistory.filter { it.gameType == type.name }
            val wins = rows.count { it.outcome == "WIN" }
            val winRate = if (rows.isNotEmpty()) (wins * 100f / rows.size) else 0f
            Triple(type, rows.size, winRate)
        }.sortedByDescending { it.second }
    }
    val maxGameCount = remember(gameStats) { maxOf(1, gameStats.maxOfOrNull { it.second } ?: 1) }

    val recentUsers = remember(users) {
        users.sortedByDescending { it.createdAt?.seconds ?: 0L }.take(6)
    }
    val dateFmt = remember { SimpleDateFormat("MMM d", Locale.US) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // KPI Summary Cards (2x2 grid)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OverviewKpiCard("REGISTERED USERS", "${users.size}", "$suspendedUsers suspended", VeloraLavender, Modifier.weight(1f))
            OverviewKpiCard("ACTIVE USERS", "$activeUsers", "Status ACTIVE", VeloraWin, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OverviewKpiCard("TOTAL GAMES PLAYED", formatTokens(totalRounds), "Live ledger", VeloraOrchid, Modifier.weight(1f))
            OverviewKpiCard("TOKENS IN PLAY", formatTokens(totalTokens), "Free-to-play", VeloraGold, Modifier.weight(1f))
        }

        // Interactive Daily User Activity Chart
        GlassCard(borderColor = VeloraPurple.copy(alpha = 0.4f), contentPadding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("DAILY USER ACTIVITY (7D)", style = MaterialTheme.typography.labelSmall, color = VeloraTextMuted)
                        Text(
                            text = "${selectedDay.dayLabel}: ${selectedDay.rounds} rounds (${selectedDay.wins} wins)",
                            style = MaterialTheme.typography.titleMedium,
                            color = VeloraTextPrimary
                        )
                    }
                    Text("LIVE", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold), color = VeloraWin)
                }

                val maxDaily = maxOf(1, dailyBuckets.maxOfOrNull { it.rounds } ?: 1)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                ) {
                    val slotW = size.width / dailyBuckets.size
                    val barW = slotW * 0.56f
                    val chartH = size.height - 8.dp.toPx()
                    dailyBuckets.forEachIndexed { i, bucket ->
                        val isSelected = i == selectedDayIndex
                        val ratio = (bucket.rounds.toFloat() / maxDaily).coerceIn(0f, 1f)
                        val barH = if (bucket.rounds == 0) 4.dp.toPx() else (chartH * ratio).coerceAtLeast(8.dp.toPx())
                        val left = i * slotW + (slotW - barW) / 2f
                        val top = chartH - barH

                        drawRoundRect(
                            color = VeloraSurfaceElevated,
                            topLeft = Offset(left, 0f),
                            size = Size(barW, chartH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                        drawRoundRect(
                            brush = if (isSelected) {
                                Brush.verticalGradient(listOf(VeloraOrchid, VeloraViolet))
                            } else {
                                Brush.verticalGradient(listOf(VeloraPurple.copy(alpha = 0.7f), VeloraViolet.copy(alpha = 0.4f)))
                            },
                            topLeft = Offset(left, top),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }
                }

                // Tappable day selector row
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    dailyBuckets.forEachIndexed { idx, bucket ->
                        val selected = idx == selectedDayIndex
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { selectedDayIndex = idx },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) VeloraViolet else Color.Transparent
                        ) {
                            Text(
                                text = bucket.dayLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal),
                                color = if (selected) VeloraTextPrimary else VeloraTextMuted,
                                modifier = Modifier.padding(vertical = 6.dp),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Game Statistics Breakdown Chart
        GlassCard(contentPadding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("GAME STATISTICS BREAKDOWN", style = MaterialTheme.typography.labelSmall, color = VeloraTextMuted)
                gameStats.forEach { (type, count, winRate) ->
                    val fraction = (count.toFloat() / maxGameCount).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(type.label, style = MaterialTheme.typography.bodyMedium, color = VeloraTextPrimary)
                            Text(
                                text = if (count > 0) "$count rounds • ${String.format(Locale.US, "%.0f%% W", winRate)}" else "0 rounds",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (count > 0) VeloraCyan else VeloraTextMuted
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50.dp))
                                .background(VeloraObsidian)
                        ) {
                            if (count > 0) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction.coerceAtLeast(0.04f))
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50.dp))
                                        .background(Brush.horizontalGradient(listOf(VeloraViolet, VeloraOrchid)))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent User Registrations table
        GlassCard(contentPadding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("RECENT REGISTRATIONS", style = MaterialTheme.typography.labelSmall, color = VeloraTextMuted)
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text("PLAYER", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = VeloraTextMuted, modifier = Modifier.weight(1.4f))
                    Text("STATUS", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = VeloraTextMuted, modifier = Modifier.weight(0.9f))
                    Text("JOINED", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = VeloraTextMuted, modifier = Modifier.weight(0.7f))
                }
                HorizontalDivider(color = VeloraBorder.copy(alpha = 0.6f))
                if (recentUsers.isEmpty()) {
                    Text("No registered users yet.", style = MaterialTheme.typography.bodyMedium, color = VeloraTextSecondary)
                } else {
                    recentUsers.forEachIndexed { idx, user ->
                        val suspended = user.status == AccountStatus.SUSPENDED.name
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onInspectUser(user) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1.4f)) {
                                Text(user.displayName, style = MaterialTheme.typography.bodyMedium, color = VeloraTextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(user.email.ifBlank { user.userId.take(12) }, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = VeloraTextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                text = user.status,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = if (suspended) VeloraLoss else VeloraWin,
                                modifier = Modifier.weight(0.9f)
                            )
                            Text(
                                text = user.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Today",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = VeloraTextSecondary,
                                modifier = Modifier.weight(0.7f)
                            )
                        }
                        if (idx < recentUsers.lastIndex) {
                            HorizontalDivider(color = VeloraBorder.copy(alpha = 0.3f))
                        }
                    }
                }
            }
        }

        // Privacy-conscious session analytics & performance (zero PII, aggregate counts only)
        val sessionMetrics by VeloraTelemetry.metrics.collectAsStateWithLifecycle()
        val topGame = sessionMetrics.gameLaunchesByType.maxByOrNull { it.value }
        GlassCard(borderColor = VeloraCyan.copy(alpha = 0.35f), contentPadding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "SESSION ENGAGEMENT & PERFORMANCE (PRIVACY-FIRST)",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 1.sp),
                    color = VeloraCyan
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("STARTUP", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = VeloraTextMuted)
                        Text(
                            text = if (sessionMetrics.startupDurationMs > 0L) "${sessionMetrics.startupDurationMs} ms" else "—",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                            color = VeloraTextPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("SCREEN VIEWS", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = VeloraTextMuted)
                        Text(
                            text = "${sessionMetrics.totalScreenViews}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                            color = VeloraTextPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1.2f)) {
                        Text("TOP GAME", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = VeloraTextMuted)
                        Text(
                            text = topGame?.let { "${it.key} (${it.value})" } ?: "—",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = VeloraOrchid,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewKpiCard(
    label: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier, borderColor = accent.copy(alpha = 0.35f), contentPadding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = VeloraTextMuted, maxLines = 1)
            Text(
                value,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                color = accent,
                maxLines = 1
            )
            Text(subtitle, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = VeloraTextSecondary, maxLines = 1)
        }
    }
}

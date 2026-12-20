package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.GameRound
import com.example.data.LeaderboardEntry
import com.example.ui.theme.VeloraBorder
import com.example.ui.theme.VeloraOrchid
import com.example.ui.theme.VeloraSurface
import com.example.ui.theme.VeloraTextPrimary
import com.example.ui.theme.VeloraTextSecondary
import com.example.ui.theme.VeloraViolet

private enum class ActivitySubTab(val label: String) {
    HISTORY("History"),
    LEADERBOARD("Ranks")
}

@Composable
fun ActivityHubScreen(
    rounds: List<GameRound>,
    leaderboard: List<LeaderboardEntry>,
    currentUserId: String,
    initialShowLeaderboard: Boolean = false
) {
    var activeSubTab by remember {
        mutableStateOf(if (initialShowLeaderboard) ActivitySubTab.LEADERBOARD else ActivitySubTab.HISTORY)
    }

    LaunchedEffect(initialShowLeaderboard) {
        if (initialShowLeaderboard) {
            activeSubTab = ActivitySubTab.LEADERBOARD
        }
    }

    Column(modifier = Modifier.fillMaxSize().testTag("activity_hub_screen")) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = VeloraSurface,
            border = BorderStroke(1.dp, VeloraBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ActivitySubTab.entries.forEach { tab ->
                    val selected = activeSubTab == tab
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) VeloraViolet else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { activeSubTab = tab }
                            .testTag("activity_subtab_${tab.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (tab == ActivitySubTab.HISTORY) Icons.Rounded.History else Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = if (selected) VeloraOrchid else VeloraTextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Box(modifier = Modifier.padding(start = 6.dp)) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) VeloraTextPrimary else VeloraTextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedContent(
            targetState = activeSubTab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "activitySubTabTransition",
            modifier = Modifier.weight(1f)
        ) { tab ->
            when (tab) {
                ActivitySubTab.HISTORY -> HistoryScreen(rounds = rounds)
                ActivitySubTab.LEADERBOARD -> LeaderboardScreen(
                    entries = leaderboard,
                    currentUserId = currentUserId
                )
            }
        }
    }
}

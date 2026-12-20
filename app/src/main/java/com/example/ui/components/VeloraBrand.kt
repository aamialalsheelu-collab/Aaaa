package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Token
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.RoundOutcome
import com.example.ui.theme.VeloraBorder
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraLavender
import com.example.ui.theme.VeloraLoss
import com.example.ui.theme.VeloraLossSoft
import com.example.ui.theme.VeloraObsidian
import com.example.ui.theme.VeloraOrchid
import com.example.ui.theme.VeloraPurple
import com.example.ui.theme.VeloraSurface
import com.example.ui.theme.VeloraSurfaceElevated
import com.example.ui.theme.VeloraSurfaceHigh
import com.example.ui.theme.VeloraTextMuted
import com.example.ui.theme.VeloraTextPrimary
import com.example.ui.theme.VeloraTextSecondary
import com.example.ui.theme.VeloraViolet
import com.example.ui.theme.VeloraVoid
import com.example.ui.theme.VeloraWin
import com.example.ui.theme.VeloraWinSoft
import java.text.NumberFormat
import java.util.Locale

fun formatTokens(value: Long): String = NumberFormat.getIntegerInstance(Locale.US).format(value)

fun formatMultiplier(value: Double): String = String.format(Locale.US, "%.2fx", value)

@Composable
fun VeloraBrandHeader(
    tokens: Long,
    onBonusClick: () -> Unit,
    modifier: Modifier = Modifier,
    notificationCount: Int = 0,
    onNotificationsClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        1.dp,
                        Brush.linearGradient(listOf(VeloraOrchid, VeloraViolet)),
                        RoundedCornerShape(12.dp)
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_velora_crown),
                    contentDescription = "VELORA Crown",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = "VELORA",
                    style = MaterialTheme.typography.titleLarge.copy(
                        letterSpacing = 2.4.sp,
                        brush = Brush.horizontalGradient(listOf(VeloraTextPrimary, VeloraLavender))
                    )
                )
                Text(
                    text = "FREE-PLAY ARCADE",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = VeloraTextMuted
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (onNotificationsClick != null) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onNotificationsClick)
                        .testTag("notifications_bell_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = VeloraSurfaceElevated,
                        border = BorderStroke(1.dp, VeloraBorder)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = "Notifications",
                                tint = if (notificationCount > 0) VeloraOrchid else VeloraLavender,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (notificationCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 6.dp, end = 6.dp)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(VeloraLoss),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = notificationCount.coerceAtMost(9).toString(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = VeloraTextPrimary
                            )
                        }
                    }
                }
            }
            TokenPill(tokens = tokens, onBonusClick = onBonusClick)
        }
    }
}

@Composable
fun TokenPill(
    tokens: Long,
    onBonusClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onBonusClick)
            .testTag("token_balance_pill"),
        shape = RoundedCornerShape(50.dp),
        color = VeloraSurfaceElevated,
        border = BorderStroke(1.dp, VeloraPurple.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Token,
                contentDescription = "Arcade tokens",
                tint = VeloraGold,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            AnimatedContent(targetState = tokens, label = "tokenCounter") { count ->
                Text(
                    text = formatTokens(count),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = VeloraTextPrimary
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(VeloraViolet, VeloraPurple))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Claim daily refill",
                    tint = VeloraVoid,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = VeloraBorder,
    contentPadding: Dp = 16.dp,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = VeloraSurface,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(modifier = Modifier.padding(contentPadding)) {
            content()
        }
    }
}

@Composable
fun NeonActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentGradient: Brush = Brush.horizontalGradient(listOf(VeloraViolet, VeloraPurple, VeloraOrchid)),
    contentColor: Color = VeloraVoid,
    testTag: String = "neon_action_button"
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = VeloraSurfaceHigh,
            contentColor = contentColor,
            disabledContentColor = VeloraTextMuted
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (enabled) accentGradient else Brush.horizontalGradient(listOf(VeloraSurfaceHigh, VeloraSurfaceHigh))
            )
            .testTag(testTag)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
fun PlayAmountSelector(
    amount: Long,
    maxAmount: Long,
    balance: Long,
    onAmountChange: (Long) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val cap = maxOf(10L, minOf(maxAmount, maxOf(10L, balance)))
    val presets = listOf(50L, 100L, 250L, 500L, 1000L).filter { it <= maxAmount }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "PLAY AMOUNT (TOKENS)",
                style = MaterialTheme.typography.labelSmall,
                color = VeloraTextMuted
            )
            Text(
                text = "${formatTokens(amount)} / ${formatTokens(maxAmount)}",
                style = MaterialTheme.typography.labelMedium,
                color = VeloraLavender
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = VeloraObsidian,
                border = BorderStroke(1.dp, VeloraBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Token,
                        contentDescription = null,
                        tint = VeloraGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatTokens(amount),
                        style = MaterialTheme.typography.titleMedium,
                        color = VeloraTextPrimary
                    )
                }
            }
            SmallAdjustChip("1/2", enabled) { onAmountChange((amount / 2L).coerceAtLeast(10L)) }
            SmallAdjustChip("2×", enabled) { onAmountChange((amount * 2L).coerceAtMost(cap)) }
            SmallAdjustChip("MAX", enabled) { onAmountChange(cap) }
        }
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(presets) { preset ->
                val selected = amount == preset
                val bg by animateColorAsState(
                    if (selected) VeloraViolet else VeloraSurfaceElevated,
                    tween(180),
                    label = "presetBg"
                )
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = enabled) {
                            onAmountChange(preset.coerceAtMost(cap))
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = bg,
                    border = BorderStroke(1.dp, if (selected) VeloraOrchid else VeloraBorder)
                ) {
                    Text(
                        text = formatTokens(preset),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) VeloraTextPrimary else VeloraTextSecondary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SmallAdjustChip(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = VeloraSurfaceElevated,
        border = BorderStroke(1.dp, VeloraBorder)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = if (enabled) VeloraLavender else VeloraTextMuted
            )
        }
    }
}

@Composable
fun OutcomeBanner(
    outcome: RoundOutcome?,
    message: String,
    multiplier: Double? = null,
    modifier: Modifier = Modifier
) {
    if (outcome == null) return
    val (bg, border, fg) = when (outcome) {
        RoundOutcome.WIN -> Triple(VeloraWinSoft, VeloraWin, VeloraWin)
        RoundOutcome.LOSS -> Triple(VeloraLossSoft, VeloraLoss, VeloraLoss)
        RoundOutcome.PUSH -> Triple(VeloraSurfaceHigh, VeloraLavender, VeloraLavender)
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = bg.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, border.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = VeloraTextPrimary,
                modifier = Modifier.weight(1f)
            )
            if (multiplier != null && multiplier > 0) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = formatMultiplier(multiplier),
                    style = MaterialTheme.typography.labelLarge,
                    color = fg
                )
            }
        }
    }
}

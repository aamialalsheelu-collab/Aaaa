package com.example.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameConfig
import com.example.data.GameType
import com.example.data.RoundOutcome
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonActionButton
import com.example.ui.components.OutcomeBanner
import com.example.ui.components.PlayAmountSelector
import com.example.ui.components.TokenPill
import com.example.ui.components.formatMultiplier
import com.example.ui.components.formatTokens
import com.example.ui.theme.VeloraBorder
import com.example.ui.theme.VeloraLavender
import com.example.ui.theme.VeloraLoss
import com.example.ui.theme.VeloraLossSoft
import com.example.ui.theme.VeloraObsidian
import com.example.ui.theme.VeloraOrchid
import com.example.ui.theme.VeloraPurple
import com.example.ui.theme.VeloraSurfaceElevated
import com.example.ui.theme.VeloraTextMuted
import com.example.ui.theme.VeloraTextPrimary
import com.example.ui.theme.VeloraTextSecondary
import com.example.ui.theme.VeloraViolet
import com.example.ui.theme.VeloraWin
import com.example.ui.theme.VeloraWinSoft
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToLong
import kotlin.random.Random

@Composable
fun DiceGameScreen(
    config: GameConfig,
    balance: Long,
    defaultPlay: Long,
    soundEnabled: Boolean = true,
    hapticsEnabled: Boolean,
    animationsEnabled: Boolean,
    suspended: Boolean,
    onBack: () -> Unit,
    onBonusClick: () -> Unit,
    onRecordRound: (GameType, Long, Double, Long, RoundOutcome, String) -> Unit
) {
    BackHandler(onBack = onBack)
    val haptics = LocalHapticFeedback.current
    val sounds = remember { SoundEffects() }
    val scope = rememberCoroutineScope()

    var playAmount by remember(defaultPlay) {
        mutableLongStateOf(defaultPlay.coerceIn(10L, maxOf(10L, minOf(config.maxPlay, balance))))
    }
    var target by remember { mutableFloatStateOf(50f) }
    var rollOver by remember { mutableStateOf(true) }
    var rolling by remember { mutableStateOf(false) }
    var lastRoll by remember { mutableStateOf<Double?>(null) }
    var lastOutcome by remember { mutableStateOf<RoundOutcome?>(null) }
    var lastMessage by remember { mutableStateOf("") }
    var lastMultiplier by remember { mutableDoubleStateOf(0.0) }
    val recentRolls = remember { mutableStateListOf<Pair<Double, Boolean>>() }

    val winChance = if (rollOver) (100.0 - target) else target.toDouble()
    val multiplier = (99.0 / winChance.coerceAtLeast(1.0)).coerceIn(1.01, 99.0)
    val potentialPayout = (playAmount * multiplier).roundToLong()

    val markerFraction by animateFloatAsState(
        targetValue = ((lastRoll ?: 50.0) / 100.0).toFloat(),
        animationSpec = if (animationsEnabled) spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow) else tween(0),
        label = "diceMarker"
    )

    val rollColor by animateColorAsState(
        targetValue = when (lastOutcome) {
            RoundOutcome.WIN -> VeloraWin
            RoundOutcome.LOSS -> VeloraLoss
            else -> VeloraLavender
        },
        animationSpec = tween(220),
        label = "diceResultColor"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GameTopBar(
            title = config.title.ifBlank { "Pulse Dice" },
            subtitle = "FREE-PLAY ORIGINALS",
            balance = balance,
            onBack = onBack,
            onBonusClick = onBonusClick
        )

        if (recentRolls.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(recentRolls) { (rollVal, won) ->
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = if (won) VeloraWinSoft else VeloraLossSoft,
                        border = BorderStroke(1.dp, (if (won) VeloraWin else VeloraLoss).copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.2f", rollVal),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (won) VeloraWin else VeloraLoss,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Main dice gauge visual card
        GlassCard(borderColor = VeloraPurple.copy(alpha = 0.4f), contentPadding = 20.dp) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = lastRoll?.let { String.format(Locale.US, "%.2f", it) } ?: "50.00",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 52.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = rollColor
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (rolling) "ROLLING..." else if (rollOver) "TARGET: OVER ${target.toInt()}" else "TARGET: UNDER ${target.toInt()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = VeloraTextSecondary
                )
                Spacer(Modifier.height(22.dp))

                // Glowing neon range track + animated marker
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                ) {
                    val trackY = size.height / 2f - 8.dp.toPx()
                    val trackH = 16.dp.toPx()
                    val corner = CornerRadius(trackH / 2f, trackH / 2f)
                    val targetX = size.width * (target / 100f)

                    // Base loss zone
                    drawRoundRect(
                        color = VeloraLoss.copy(alpha = 0.45f),
                        topLeft = Offset(0f, trackY),
                        size = Size(size.width, trackH),
                        cornerRadius = corner
                    )
                    // Win zone overlay
                    if (rollOver) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(listOf(VeloraViolet, VeloraWin)),
                            topLeft = Offset(targetX, trackY),
                            size = Size((size.width - targetX).coerceAtLeast(0f), trackH),
                            cornerRadius = corner
                        )
                    } else {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(listOf(VeloraWin, VeloraViolet)),
                            topLeft = Offset(0f, trackY),
                            size = Size(targetX.coerceAtLeast(0f), trackH),
                            cornerRadius = corner
                        )
                    }
                    // Target divider notch
                    drawLine(
                        color = VeloraTextPrimary,
                        start = Offset(targetX, 2.dp.toPx()),
                        end = Offset(targetX, size.height - 2.dp.toPx()),
                        strokeWidth = 2.5.dp.toPx()
                    )
                    // Marker diamond/circle
                    val mX = (size.width * markerFraction).coerceIn(10.dp.toPx(), size.width - 10.dp.toPx())
                    drawCircle(
                        color = rollColor.copy(alpha = 0.35f),
                        radius = 16.dp.toPx(),
                        center = Offset(mX, size.height / 2f)
                    )
                    drawCircle(
                        color = VeloraObsidian,
                        radius = 10.dp.toPx(),
                        center = Offset(mX, size.height / 2f)
                    )
                    drawCircle(
                        color = rollColor,
                        radius = 6.dp.toPx(),
                        center = Offset(mX, size.height / 2f)
                    )
                }

                Spacer(Modifier.height(10.dp))
                Slider(
                    value = target,
                    onValueChange = { if (!rolling) target = it.coerceIn(5f, 95f) },
                    valueRange = 5f..95f,
                    colors = SliderDefaults.colors(
                        thumbColor = VeloraOrchid,
                        activeTrackColor = VeloraPurple,
                        inactiveTrackColor = VeloraSurfaceElevated
                    ),
                    modifier = Modifier.testTag("dice_target_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DiceMetricTile("MULTIPLIER", formatMultiplier(multiplier), VeloraOrchid, Modifier.weight(1f))
                    DiceMetricTile("WIN CHANCE", String.format(Locale.US, "%.0f%%", winChance), VeloraLavender, Modifier.weight(1f))
                    DiceMetricTile("PAYOUT", formatTokens(potentialPayout), VeloraWin, Modifier.weight(1f))
                }
            }
        }

        OutcomeBanner(outcome = lastOutcome, message = lastMessage, multiplier = lastMultiplier)

        // Controls card
        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                PlayAmountSelector(
                    amount = playAmount,
                    maxAmount = config.maxPlay,
                    balance = balance,
                    enabled = !rolling,
                    onAmountChange = { playAmount = it }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = !rolling) { rollOver = !rollOver }
                            .testTag("dice_mode_toggle"),
                        shape = RoundedCornerShape(16.dp),
                        color = VeloraSurfaceElevated,
                        border = BorderStroke(1.dp, VeloraBorder)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = VeloraLavender)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (rollOver) "Over ${target.toInt()}" else "Under ${target.toInt()}",
                                style = MaterialTheme.typography.labelLarge,
                                color = VeloraTextPrimary
                            )
                        }
                    }

                    NeonActionButton(
                        text = if (rolling) "Rolling..." else "ROLL DICE",
                        enabled = !rolling && !suspended && config.enabled && balance >= playAmount && playAmount >= 10L,
                        testTag = "dice_roll_button",
                        modifier = Modifier.weight(1.35f),
                        onClick = {
                            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            sounds.playTap(soundEnabled)
                            rolling = true
                            scope.launch {
                                val steps = if (animationsEnabled) 7 else 1
                                repeat(steps) {
                                    lastRoll = Random.nextDouble(0.0, 100.0)
                                    delay(if (animationsEnabled) 45L else 0L)
                                }
                                val result = (Random.nextDouble(0.0, 100.0) * 100).roundToLong() / 100.0
                                val won = if (rollOver) result > target else result < target
                                val payout = if (won) potentialPayout else 0L
                                val outcome = if (won) RoundOutcome.WIN else RoundOutcome.LOSS
                                lastRoll = result
                                lastOutcome = outcome
                                lastMultiplier = if (won) multiplier else 0.0
                                lastMessage = if (won) {
                                    "Rolled %.2f! Won %s tokens.".format(Locale.US, result, formatTokens(payout - playAmount))
                                } else {
                                    "Rolled %.2f. Missed target %s %d.".format(Locale.US, result, if (rollOver) ">" else "<", target.toInt())
                                }
                                recentRolls.add(0, result to won)
                                if (recentRolls.size > 10) recentRolls.removeAt(recentRolls.lastIndex)
                                if (hapticsEnabled && won) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (won) sounds.playWin(soundEnabled) else sounds.playLoss(soundEnabled)
                                rolling = false
                                onRecordRound(
                                    GameType.DICE,
                                    playAmount,
                                    if (won) multiplier else 0.0,
                                    payout,
                                    outcome,
                                    "Rolled %.2f (%s %d)".format(Locale.US, result, if (rollOver) ">" else "<", target.toInt())
                                )
                            }
                        }
                    )
                }
            }
        }
        if (suspended) {
            Text(
                text = "Your account is currently suspended. Contact Support to resume play.",
                style = MaterialTheme.typography.bodyMedium,
                color = VeloraLoss
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
internal fun GameTopBar(
    title: String,
    subtitle: String,
    balance: Long,
    onBack: () -> Unit,
    onBonusClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("game_back_button")) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to Lounge",
                    tint = VeloraTextPrimary
                )
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge, color = VeloraTextPrimary)
                Text(subtitle, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = VeloraTextMuted)
            }
        }
        TokenPill(tokens = balance, onBonusClick = onBonusClick)
    }
}

@Composable
private fun DiceMetricTile(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = VeloraObsidian,
        border = BorderStroke(1.dp, VeloraBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = VeloraTextMuted)
            Spacer(Modifier.height(2.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = valueColor
            )
        }
    }
}

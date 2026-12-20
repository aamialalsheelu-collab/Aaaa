package com.example.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.example.ui.components.formatTokens
import com.example.ui.theme.VeloraBorder
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraLavender
import com.example.ui.theme.VeloraLoss
import com.example.ui.theme.VeloraObsidian
import com.example.ui.theme.VeloraOrchid
import com.example.ui.theme.VeloraPurple
import com.example.ui.theme.VeloraSurfaceElevated
import com.example.ui.theme.VeloraTextMuted
import com.example.ui.theme.VeloraTextPrimary
import com.example.ui.theme.VeloraViolet
import com.example.ui.theme.VeloraWin
import kotlinx.coroutines.launch
import kotlin.math.roundToLong
import kotlin.random.Random

private val WHEEL_ORDER = listOf(
    0, 32, 15, 19, 4, 21, 2, 25, 17, 34, 6, 27, 13, 36, 11, 30, 8, 23, 10,
    5, 24, 16, 33, 1, 20, 14, 31, 9, 22, 18, 29, 7, 28, 12, 35, 3, 26
)
private val RED_NUMBERS = setOf(1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36)

private enum class RouletteBet(val label: String, val mult: Double, val accent: Color) {
    CRIMSON("RED (2×)", 2.0, VeloraLoss),
    OBSIDIAN("BLACK (2×)", 2.0, VeloraLavender),
    ZERO("ZERO (14×)", 14.0, VeloraWin),
    EVEN("EVEN (2×)", 2.0, VeloraPurple),
    ODD("ODD (2×)", 2.0, VeloraOrchid)
}

private fun pocketColor(number: Int): Color = when {
    number == 0 -> VeloraWin
    number in RED_NUMBERS -> VeloraLoss
    else -> Color(0xFF1E1635)
}

@Composable
fun RouletteGameScreen(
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
    var selectedBet by remember { mutableStateOf(RouletteBet.CRIMSON) }
    var spinning by remember { mutableStateOf(false) }
    val wheelRotation = remember { Animatable(0f) }
    var lastNumber by remember { mutableStateOf<Int?>(null) }
    var lastOutcome by remember { mutableStateOf<RoundOutcome?>(null) }
    var lastMessage by remember { mutableStateOf("") }
    var lastMult by remember { mutableDoubleStateOf(0.0) }
    val recentNumbers = remember { mutableStateListOf<Int>() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GameTopBar(
            title = config.title.ifBlank { "Apex Roulette" },
            subtitle = "SINGLE-ZERO WHEEL",
            balance = balance,
            onBack = onBack,
            onBonusClick = onBonusClick
        )

        if (recentNumbers.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(recentNumbers) { num ->
                    Surface(
                        modifier = Modifier.size(34.dp),
                        shape = CircleShape,
                        color = pocketColor(num),
                        border = BorderStroke(1.dp, VeloraTextPrimary.copy(alpha = 0.25f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = num.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = VeloraTextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Wheel centerpiece
        GlassCard(borderColor = VeloraPurple.copy(alpha = 0.45f), contentPadding = 18.dp) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(modifier = Modifier.size(220.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sweep = 360f / WHEEL_ORDER.size
                        val diameter = size.minDimension
                        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)

                        rotate(wheelRotation.value) {
                            WHEEL_ORDER.forEachIndexed { i, num ->
                                drawArc(
                                    color = pocketColor(num),
                                    startAngle = i * sweep - 90f,
                                    sweepAngle = sweep,
                                    useCenter = true,
                                    topLeft = topLeft,
                                    size = Size(diameter, diameter)
                                )
                            }
                        }
                        // Inner hub obsidian ring
                        drawCircle(color = VeloraObsidian, radius = diameter * 0.31f)
                        drawCircle(
                            color = VeloraPurple.copy(alpha = 0.7f),
                            radius = diameter * 0.31f,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx())
                        )
                        // Pointer notch at top
                        drawCircle(color = VeloraGold, radius = 7.dp.toPx(), center = Offset(size.width / 2f, 6.dp.toPx()))
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = lastNumber?.toString() ?: "—",
                            style = MaterialTheme.typography.displayMedium.copy(fontSize = 38.sp),
                            color = if (lastNumber != null) {
                                if (lastNumber == 0) VeloraWin else if (lastNumber in RED_NUMBERS) VeloraLoss else VeloraLavender
                            } else VeloraTextPrimary
                        )
                        Text(
                            text = when {
                                spinning -> "SPINNING"
                                lastNumber == null -> "READY"
                                lastNumber == 0 -> "ZERO"
                                lastNumber in RED_NUMBERS -> "RED"
                                else -> "BLACK"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = VeloraTextMuted
                        )
                    }
                }
            }
        }

        OutcomeBanner(outcome = lastOutcome, message = lastMessage, multiplier = lastMult)

        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("SELECT BET", style = MaterialTheme.typography.labelSmall, color = VeloraTextMuted)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(RouletteBet.CRIMSON, RouletteBet.OBSIDIAN, RouletteBet.ZERO).forEach { bet ->
                        RouletteBetChip(bet, selectedBet == bet, !spinning, Modifier.weight(1f)) {
                            selectedBet = bet
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(RouletteBet.EVEN, RouletteBet.ODD).forEach { bet ->
                        RouletteBetChip(bet, selectedBet == bet, !spinning, Modifier.weight(1f)) {
                            selectedBet = bet
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                PlayAmountSelector(
                    amount = playAmount,
                    maxAmount = config.maxPlay,
                    balance = balance,
                    enabled = !spinning,
                    onAmountChange = { playAmount = it }
                )

                NeonActionButton(
                    text = if (spinning) "SPINNING..." else "SPIN WHEEL",
                    enabled = !spinning && !suspended && config.enabled && balance >= playAmount && playAmount >= 10L,
                    testTag = "roulette_spin_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        sounds.playTap(soundEnabled)
                        spinning = true
                        lastOutcome = null
                        scope.launch {
                            val idx = Random.nextInt(WHEEL_ORDER.size)
                            val resultNum = WHEEL_ORDER[idx]
                            val sweep = 360f / WHEEL_ORDER.size
                            val targetDeg = (wheelRotation.value - (wheelRotation.value % 360f)) +
                                (if (animationsEnabled) 1440f else 360f) - (idx * sweep) - (sweep / 2f)
                            wheelRotation.animateTo(
                                targetValue = targetDeg,
                                animationSpec = tween(
                                    durationMillis = if (animationsEnabled) 2200 else 120,
                                    easing = FastOutSlowInEasing
                                )
                            )
                            val won = when (selectedBet) {
                                RouletteBet.CRIMSON -> resultNum in RED_NUMBERS
                                RouletteBet.OBSIDIAN -> resultNum != 0 && resultNum !in RED_NUMBERS
                                RouletteBet.ZERO -> resultNum == 0
                                RouletteBet.EVEN -> resultNum != 0 && resultNum % 2 == 0
                                RouletteBet.ODD -> resultNum % 2 == 1
                            }
                            val payout = if (won) (playAmount * selectedBet.mult).roundToLong() else 0L
                            val outcome = if (won) RoundOutcome.WIN else RoundOutcome.LOSS
                            lastNumber = resultNum
                            lastOutcome = outcome
                            lastMult = if (won) selectedBet.mult else 0.0
                            lastMessage = if (won) {
                                "Ball landed on $resultNum! Won +${formatTokens(payout - playAmount)} tokens."
                            } else {
                                "Landed on $resultNum. Missed ${selectedBet.label}."
                            }
                            recentNumbers.add(0, resultNum)
                            if (recentNumbers.size > 10) recentNumbers.removeAt(recentNumbers.lastIndex)
                            if (hapticsEnabled && won) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (won) sounds.playWin(soundEnabled) else sounds.playLoss(soundEnabled)
                            spinning = false
                            onRecordRound(
                                GameType.ROULETTE,
                                playAmount,
                                if (won) selectedBet.mult else 0.0,
                                payout,
                                outcome,
                                "Landed $resultNum (${selectedBet.name})"
                            )
                        }
                    }
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun RouletteBetChip(
    bet: RouletteBet,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) VeloraViolet else VeloraSurfaceElevated,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) VeloraOrchid else bet.accent.copy(alpha = 0.45f))
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = bet.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) VeloraTextPrimary else bet.accent
            )
        }
    }
}

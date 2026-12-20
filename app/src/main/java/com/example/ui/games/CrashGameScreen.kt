package com.example.ui.games

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.ui.theme.VeloraViolet
import com.example.ui.theme.VeloraWin
import com.example.ui.theme.VeloraWinSoft
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.exp
import kotlin.math.roundToLong
import kotlin.random.Random

@Composable
fun CrashGameScreen(
    config: GameConfig,
    balance: Long,
    defaultPlay: Long,
    soundEnabled: Boolean = true,
    hapticsEnabled: Boolean,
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
    var autoCashout by remember { mutableDoubleStateOf(2.0) }
    var running by remember { mutableStateOf(false) }
    var crashed by remember { mutableStateOf(false) }
    var cashedOut by remember { mutableStateOf(false) }
    var currentMult by remember { mutableDoubleStateOf(1.0) }
    var crashPoint by remember { mutableDoubleStateOf(1.0) }
    var elapsedSec by remember { mutableDoubleStateOf(0.0) }
    var activeJob by remember { mutableStateOf<Job?>(null) }

    var lastOutcome by remember { mutableStateOf<RoundOutcome?>(null) }
    var lastMessage by remember { mutableStateOf("") }
    var lastResultMult by remember { mutableDoubleStateOf(0.0) }
    val recentCrashes = remember { mutableStateListOf<Double>() }

    fun finishCashOut(atMult: Double) {
        if (!running || cashedOut || crashed) return
        activeJob?.cancel()
        cashedOut = true
        running = false
        val payout = (playAmount * atMult).roundToLong()
        lastOutcome = RoundOutcome.WIN
        lastResultMult = atMult
        lastMessage = "Ejected at ${formatMultiplier(atMult)}! Won +${formatTokens(payout - playAmount)} tokens."
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        sounds.playWin(soundEnabled)
        recentCrashes.add(0, atMult)
        if (recentCrashes.size > 10) recentCrashes.removeAt(recentCrashes.lastIndex)
        onRecordRound(
            GameType.CRASH,
            playAmount,
            atMult,
            payout,
            RoundOutcome.WIN,
            "Ejected at ${formatMultiplier(atMult)}"
        )
    }

    fun launchRound() {
        if (running || suspended || balance < playAmount || playAmount < 10L) return
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        sounds.playTap(soundEnabled)
        // Generate fair crash curve with heavy tail
        val u = Random.nextDouble(0.01, 0.999)
        crashPoint = (0.97 / (1.0 - u)).coerceIn(1.05, 25.0)
        running = true
        crashed = false
        cashedOut = false
        currentMult = 1.0
        elapsedSec = 0.0
        lastOutcome = null

        activeJob = scope.launch {
            val startTime = System.currentTimeMillis()
            while (running) {
                val t = (System.currentTimeMillis() - startTime) / 1000.0
                elapsedSec = t
                val next = exp(t * 0.28).coerceAtLeast(1.0)
                if (next >= autoCashout && autoCashout > 1.0 && autoCashout < crashPoint) {
                    currentMult = autoCashout
                    finishCashOut(autoCashout)
                    return@launch
                }
                if (next >= crashPoint) {
                    currentMult = crashPoint
                    crashed = true
                    running = false
                    lastOutcome = RoundOutcome.LOSS
                    lastResultMult = crashPoint
                    lastMessage = "Imploded at ${formatMultiplier(crashPoint)}! Better timing next launch."
                    sounds.playLoss(soundEnabled)
                    recentCrashes.add(0, crashPoint)
                    if (recentCrashes.size > 10) recentCrashes.removeAt(recentCrashes.lastIndex)
                    onRecordRound(
                        GameType.CRASH,
                        playAmount,
                        0.0,
                        0L,
                        RoundOutcome.LOSS,
                        "Imploded at ${formatMultiplier(crashPoint)}"
                    )
                    return@launch
                }
                currentMult = next
                delay(32L)
            }
        }
    }

    val curveColor = when {
        crashed -> VeloraLoss
        cashedOut -> VeloraWin
        else -> VeloraOrchid
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GameTopBar(
            title = config.title.ifBlank { "Nova Crash" },
            subtitle = "ARCADE MULTIPLIER",
            balance = balance,
            onBack = {
                activeJob?.cancel()
                onBack()
            },
            onBonusClick = onBonusClick
        )

        if (recentCrashes.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(recentCrashes) { value ->
                    val high = value >= 2.0
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = if (high) VeloraWinSoft else VeloraLossSoft,
                        border = BorderStroke(1.dp, (if (high) VeloraWin else VeloraLoss).copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = formatMultiplier(value),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (high) VeloraWin else VeloraLoss,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Trajectory canvas card
        GlassCard(borderColor = curveColor.copy(alpha = 0.55f), contentPadding = 0.dp) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(VeloraObsidian, Color(0xFF140B29))
                        )
                    )
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                    // Subtle grid lines
                    val gridRows = 4
                    for (i in 0..gridRows) {
                        val y = size.height * (i / gridRows.toFloat())
                        drawLine(
                            color = VeloraBorder.copy(alpha = 0.4f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    val progress = ((elapsedSec / 6.0).coerceIn(0.02, 1.0)).toFloat()
                    val endX = size.width * progress
                    val multHeight = ((currentMult - 1.0) / 5.0).coerceIn(0.0, 1.0).toFloat()
                    val endY = size.height * (1f - multHeight * 0.88f) - 10f

                    val path = Path().apply {
                        moveTo(0f, size.height)
                        val segments = 32
                        for (i in 1..segments) {
                            val frac = i / segments.toFloat()
                            val x = endX * frac
                            val y = size.height - (size.height - endY) * (frac * frac)
                            lineTo(x, y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(path)
                        lineTo(endX, size.height)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(curveColor.copy(alpha = 0.35f), Color.Transparent)
                        )
                    )
                    drawPath(
                        path = path,
                        color = curveColor,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Comet / rocket head glow
                    drawCircle(curveColor.copy(alpha = 0.32f), radius = 18.dp.toPx(), center = Offset(endX, endY))
                    drawCircle(VeloraTextPrimary, radius = 6.dp.toPx(), center = Offset(endX, endY))
                }

                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = formatMultiplier(currentMult),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 54.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = curveColor
                    )
                    Text(
                        text = when {
                            crashed -> "IMPLODED"
                            cashedOut -> "CASHED OUT"
                            running -> "POTENTIAL: ${formatTokens((playAmount * currentMult).roundToLong())}"
                            else -> "READY FOR LAUNCH"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = VeloraTextPrimary.copy(alpha = 0.85f)
                    )
                }
            }
        }

        OutcomeBanner(outcome = lastOutcome, message = lastMessage, multiplier = lastResultMult)

        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                PlayAmountSelector(
                    amount = playAmount,
                    maxAmount = config.maxPlay,
                    balance = balance,
                    enabled = !running,
                    onAmountChange = { playAmount = it }
                )

                Text(
                    text = "AUTO-CASHOUT TARGET",
                    style = MaterialTheme.typography.labelSmall,
                    color = VeloraTextMuted
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1.5, 2.0, 3.0, 5.0, 10.0).forEach { target ->
                        val selected = autoCashout == target
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !running) { autoCashout = target },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) VeloraViolet else VeloraSurfaceElevated,
                            border = BorderStroke(1.dp, if (selected) VeloraOrchid else VeloraBorder)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = formatMultiplier(target),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) VeloraTextPrimary else VeloraLavender
                                )
                            }
                        }
                    }
                }

                if (running) {
                    NeonActionButton(
                        text = "CASH OUT • ${formatTokens((playAmount * currentMult).roundToLong())}",
                        accentGradient = Brush.horizontalGradient(listOf(VeloraWin, Color(0xFF34D399))),
                        testTag = "crash_cashout_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { finishCashOut(currentMult) }
                    )
                } else {
                    NeonActionButton(
                        text = "LAUNCH NOVA",
                        enabled = !suspended && config.enabled && balance >= playAmount && playAmount >= 10L,
                        testTag = "crash_launch_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { launchRound() }
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

package com.example.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.example.ui.components.formatMultiplier
import com.example.ui.components.formatTokens
import com.example.ui.theme.VeloraBorder
import com.example.ui.theme.VeloraCyan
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
import kotlin.math.roundToLong
import kotlin.random.Random

private const val TOTAL_TILES = 25
private const val GRID_SIZE = 5
private const val MINES_FAIR_EDGE = 0.97

private fun computeMinesMultiplier(mineCount: Int, revealedSafe: Int): Double {
    if (revealedSafe <= 0) return 1.0
    var probability = 1.0
    for (i in 0 until revealedSafe) {
        val safeRemaining = (TOTAL_TILES - mineCount - i).toDouble()
        val totalRemaining = (TOTAL_TILES - i).toDouble()
        if (totalRemaining <= 0.0 || safeRemaining <= 0.0) return 1.0
        probability *= safeRemaining / totalRemaining
    }
    return (MINES_FAIR_EDGE / probability).coerceIn(1.01, 999.0)
}

@Composable
fun MinesGameScreen(
    config: GameConfig,
    balance: Long,
    defaultPlay: Long,
    soundEnabled: Boolean = true,
    hapticsEnabled: Boolean = true,
    animationsEnabled: Boolean = true,
    suspended: Boolean = false,
    onBack: () -> Unit,
    onBonusClick: () -> Unit,
    onRecordRound: (GameType, Long, Double, Long, RoundOutcome, String) -> Unit
) {
    BackHandler(onBack = onBack)
    val haptics = LocalHapticFeedback.current
    val sounds = remember { SoundEffects() }

    var playAmount by remember(defaultPlay) {
        mutableLongStateOf(defaultPlay.coerceIn(10L, maxOf(10L, minOf(config.maxPlay, balance))))
    }
    var activeStake by remember { mutableLongStateOf(0L) }
    var mineCount by remember { mutableIntStateOf(3) }
    var inRound by remember { mutableStateOf(false) }
    var boardRevealed by remember { mutableStateOf(false) }
    val minePositions = remember { mutableStateListOf<Int>() }
    val revealedTiles = remember { mutableStateListOf<Int>() }
    var hitMineIndex by remember { mutableIntStateOf(-1) }

    var lastOutcome by remember { mutableStateOf<RoundOutcome?>(null) }
    var lastMessage by remember { mutableStateOf("") }
    var lastMult by remember { mutableDoubleStateOf(0.0) }

    val safeFound = revealedTiles.count { it !in minePositions }
    val safeTarget = TOTAL_TILES - mineCount
    val currentMult = if (inRound && safeFound > 0) computeMinesMultiplier(mineCount, safeFound) else 1.0
    val nextMult = computeMinesMultiplier(mineCount, (safeFound + 1).coerceAtMost(safeTarget))
    val currentPayout = if (safeFound > 0) (activeStake * currentMult).roundToLong() else activeStake

    fun finishRound(outcome: RoundOutcome, mult: Double, payout: Long, message: String, summary: String) {
        inRound = false
        boardRevealed = true
        lastOutcome = outcome
        lastMult = mult
        lastMessage = message
        onRecordRound(GameType.MINES, activeStake, mult, payout, outcome, summary)
    }

    fun startRound() {
        if (inRound || suspended || !config.enabled || balance < playAmount || playAmount < 10L) return
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        sounds.playTap(soundEnabled)
        activeStake = playAmount
        minePositions.clear()
        revealedTiles.clear()
        hitMineIndex = -1
        boardRevealed = false
        lastOutcome = null
        lastMessage = ""
        lastMult = 0.0

        val pool = (0 until TOTAL_TILES).toMutableList()
        pool.shuffle(Random.Default)
        minePositions.addAll(pool.take(mineCount))
        inRound = true
    }

    fun cashOut() {
        if (!inRound || safeFound <= 0) return
        val mult = computeMinesMultiplier(mineCount, safeFound)
        val payout = (activeStake * mult).roundToLong().coerceAtLeast(activeStake)
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        sounds.playWin(soundEnabled)
        finishRound(
            outcome = RoundOutcome.WIN,
            mult = mult,
            payout = payout,
            message = "Cashed out with $safeFound gems at ${formatMultiplier(mult)}! Won +${formatTokens(payout - activeStake)} tokens.",
            summary = "$safeFound gems • $mineCount mines (${formatMultiplier(mult)})"
        )
    }

    fun onTileTap(index: Int) {
        if (!inRound || index in revealedTiles) return
        if (index in minePositions) {
            hitMineIndex = index
            revealedTiles.add(index)
            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            sounds.playLoss(soundEnabled)
            finishRound(
                outcome = RoundOutcome.LOSS,
                mult = 0.0,
                payout = 0L,
                message = "Hit a plasma mine after $safeFound gems! Better luck next round.",
                summary = "Hit mine ($safeFound/$safeTarget gems, $mineCount mines)"
            )
        } else {
            revealedTiles.add(index)
            if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            sounds.playGem(soundEnabled)
            if (safeFound + 1 >= safeTarget) {
                val mult = computeMinesMultiplier(mineCount, safeTarget)
                val payout = (activeStake * mult).roundToLong().coerceAtLeast(activeStake)
                sounds.playWin(soundEnabled)
                finishRound(
                    outcome = RoundOutcome.WIN,
                    mult = mult,
                    payout = payout,
                    message = "Cleared all $safeTarget gems! Huge ${formatMultiplier(mult)} win!",
                    summary = "Board cleared ($safeTarget gems, $mineCount mines)"
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GameTopBar(
            title = config.title.ifBlank { "Nebula Mines" },
            subtitle = "PUZZLE ORIGINALS",
            balance = balance,
            onBack = onBack,
            onBonusClick = onBonusClick
        )

        // Multiplier metrics strip
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MinesMetricBox("GEMS", "$safeFound / $safeTarget", VeloraCyan, Modifier.weight(1f))
            MinesMetricBox("CURRENT", formatMultiplier(currentMult), VeloraOrchid, Modifier.weight(1f))
            MinesMetricBox("NEXT TILE", formatMultiplier(nextMult), VeloraWin, Modifier.weight(1f))
        }

        // 5x5 Neon Grid Card
        GlassCard(borderColor = VeloraPurple.copy(alpha = 0.45f), contentPadding = 12.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in 0 until GRID_SIZE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (col in 0 until GRID_SIZE) {
                            val idx = row * GRID_SIZE + col
                            val isRevealed = idx in revealedTiles
                            val isMine = idx in minePositions
                            val showMine = isMine && (isRevealed || boardRevealed)
                            val showGem = !isMine && (isRevealed || boardRevealed)
                            val isExploded = idx == hitMineIndex

                            MinesTile(
                                index = idx,
                                isRevealed = isRevealed,
                                showMine = showMine,
                                showGem = showGem,
                                isExploded = isExploded,
                                dimReveal = boardRevealed && !isRevealed,
                                clickable = inRound && !isRevealed,
                                animationsEnabled = animationsEnabled,
                                onClick = { onTileTap(idx) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        OutcomeBanner(outcome = lastOutcome, message = lastMessage, multiplier = lastMult)

        // Controls Card
        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "MINES COUNT",
                    style = MaterialTheme.typography.labelSmall,
                    color = VeloraTextMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1, 3, 5, 10, 15).forEach { count ->
                        val selected = mineCount == count
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !inRound) {
                                    mineCount = count
                                    sounds.playTap(soundEnabled)
                                }
                                .testTag("mines_count_$count"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) VeloraViolet else VeloraSurfaceElevated,
                            border = BorderStroke(1.dp, if (selected) VeloraOrchid else VeloraBorder)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                    color = if (selected) VeloraTextPrimary else VeloraLavender
                                )
                            }
                        }
                    }
                }

                PlayAmountSelector(
                    amount = playAmount,
                    maxAmount = config.maxPlay,
                    balance = balance,
                    enabled = !inRound,
                    onAmountChange = { playAmount = it }
                )

                if (inRound) {
                    NeonActionButton(
                        text = if (safeFound > 0) "CASH OUT • ${formatTokens(currentPayout)}" else "PICK A TILE",
                        enabled = safeFound > 0,
                        accentGradient = Brush.horizontalGradient(listOf(VeloraWin, Color(0xFF34D399))),
                        testTag = "mines_cashout_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { cashOut() }
                    )
                } else {
                    NeonActionButton(
                        text = "START ROUND",
                        enabled = !suspended && config.enabled && balance >= playAmount && playAmount >= 10L,
                        testTag = "mines_start_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { startRound() }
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
private fun MinesMetricBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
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
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                color = color
            )
        }
    }
}

@Composable
private fun MinesTile(
    index: Int,
    isRevealed: Boolean,
    showMine: Boolean,
    showGem: Boolean,
    isExploded: Boolean,
    dimReveal: Boolean,
    clickable: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (isRevealed) 0.96f else 1f,
        animationSpec = if (animationsEnabled) spring(dampingRatio = 0.65f) else tween(0),
        label = "tileScale"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            isExploded -> VeloraLoss
            showMine -> VeloraLossSoft
            showGem && isRevealed -> VeloraWinSoft
            showGem -> VeloraObsidian
            else -> VeloraSurfaceElevated
        },
        animationSpec = tween(if (animationsEnabled) 180 else 0),
        label = "tileBg"
    )
    val borderColor = when {
        isExploded -> VeloraLoss
        showMine -> VeloraLoss.copy(alpha = 0.8f)
        showGem && isRevealed -> VeloraWin
        showGem -> VeloraCyan.copy(alpha = 0.35f)
        else -> VeloraBorder
    }

    Surface(
        modifier = modifier
            .aspectRatio(1f)
            .scale(scale)
            .alpha(if (dimReveal) 0.45f else 1f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = clickable, onClick = onClick)
            .testTag("mines_tile_$index"),
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(if (isRevealed) 1.5.dp else 1.dp, borderColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .let { mod ->
                    if (!showMine && !showGem) {
                        mod.background(
                            Brush.linearGradient(
                                listOf(VeloraSurfaceElevated, Color(0xFF21163E))
                            )
                        )
                    } else mod
                },
            contentAlignment = Alignment.Center
        ) {
            when {
                showMine -> Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = "Plasma mine",
                    tint = if (isExploded) VeloraTextPrimary else VeloraLoss,
                    modifier = Modifier.size(26.dp)
                )
                showGem -> Icon(
                    imageVector = Icons.Rounded.Diamond,
                    contentDescription = "Amethyst gem",
                    tint = if (isRevealed) VeloraWin else VeloraCyan,
                    modifier = Modifier.size(26.dp)
                )
                else -> Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(RoundedCornerShape(50.dp))
                        .background(VeloraPurple.copy(alpha = 0.4f))
                )
            }
        }
    }
}

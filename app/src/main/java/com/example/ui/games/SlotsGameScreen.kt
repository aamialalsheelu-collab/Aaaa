package com.example.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.ui.theme.VeloraViolet
import com.example.ui.theme.VeloraWin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToLong
import kotlin.random.Random

private enum class SlotSymbol(
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val tripleMult: Double,
    val weight: Int
) {
    CROWN("CROWN", Icons.Rounded.WorkspacePremium, VeloraGold, 25.0, 5),
    DIAMOND("DIAMOND", Icons.Rounded.Diamond, VeloraCyan, 12.0, 10),
    STAR("STAR", Icons.Rounded.Stars, VeloraOrchid, 7.0, 16),
    BOLT("BOLT", Icons.Rounded.Bolt, VeloraPurple, 5.0, 22),
    SPARK("SPARK", Icons.Rounded.AutoAwesome, VeloraLavender, 3.0, 24),
    HEART("RUBY", Icons.Rounded.Favorite, VeloraLoss, 2.5, 23);

    companion object {
        private val pool = entries.flatMap { sym -> List(sym.weight) { sym } }
        fun spinRandom(): SlotSymbol = pool[Random.nextInt(pool.size)]
    }
}

@Composable
fun SlotsGameScreen(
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
    var spinning by remember { mutableStateOf(false) }
    var reel1 by remember { mutableStateOf(SlotSymbol.CROWN) }
    var reel2 by remember { mutableStateOf(SlotSymbol.DIAMOND) }
    var reel3 by remember { mutableStateOf(SlotSymbol.CROWN) }
    var lastOutcome by remember { mutableStateOf<RoundOutcome?>(null) }
    var lastMessage by remember { mutableStateOf("") }
    var lastMult by remember { mutableDoubleStateOf(0.0) }

    val frameGlow by animateColorAsState(
        targetValue = when (lastOutcome) {
            RoundOutcome.WIN -> VeloraWin
            RoundOutcome.LOSS -> VeloraBorder
            else -> VeloraPurple
        },
        animationSpec = tween(250),
        label = "slotGlow"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GameTopBar(
            title = config.title.ifBlank { "Amethyst Slots" },
            subtitle = "TRIPLE NEON REELS",
            balance = balance,
            onBack = onBack,
            onBonusClick = onBonusClick
        )

        // Slot cabinet display
        GlassCard(borderColor = frameGlow, contentPadding = 18.dp) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "ROYAL PAYLINE",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                    color = VeloraLavender
                )
                Spacer(Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(listOf(VeloraObsidian, Color(0xFF1B1035), VeloraObsidian)),
                            RoundedCornerShape(20.dp)
                        )
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SlotReelBox(reel1, lastOutcome == RoundOutcome.WIN, Modifier.weight(1f))
                        SlotReelBox(reel2, lastOutcome == RoundOutcome.WIN, Modifier.weight(1f))
                        SlotReelBox(reel3, lastOutcome == RoundOutcome.WIN, Modifier.weight(1f))
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Any 2 matching symbols pay 1.5x • 3 matching pay up to 25x",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = VeloraTextMuted
                )
            }
        }

        OutcomeBanner(outcome = lastOutcome, message = lastMessage, multiplier = lastMult)

        // Controls
        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                PlayAmountSelector(
                    amount = playAmount,
                    maxAmount = config.maxPlay,
                    balance = balance,
                    enabled = !spinning,
                    onAmountChange = { playAmount = it }
                )

                NeonActionButton(
                    text = if (spinning) "SPINNING..." else "SPIN REELS",
                    enabled = !spinning && !suspended && config.enabled && balance >= playAmount && playAmount >= 10L,
                    testTag = "slots_spin_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        sounds.playTap(soundEnabled)
                        spinning = true
                        lastOutcome = null
                        scope.launch {
                            val r1Final = SlotSymbol.spinRandom()
                            val r2Final = SlotSymbol.spinRandom()
                            val r3Final = SlotSymbol.spinRandom()
                            if (animationsEnabled) {
                                repeat(6) {
                                    reel1 = SlotSymbol.spinRandom()
                                    reel2 = SlotSymbol.spinRandom()
                                    reel3 = SlotSymbol.spinRandom()
                                    delay(55L)
                                }
                                reel1 = r1Final
                                repeat(5) {
                                    reel2 = SlotSymbol.spinRandom()
                                    reel3 = SlotSymbol.spinRandom()
                                    delay(60L)
                                }
                                reel2 = r2Final
                                repeat(4) {
                                    reel3 = SlotSymbol.spinRandom()
                                    delay(65L)
                                }
                            }
                            reel1 = r1Final
                            reel2 = r2Final
                            reel3 = r3Final

                            val mult = when {
                                r1Final == r2Final && r2Final == r3Final -> r1Final.tripleMult
                                r1Final == r2Final || r2Final == r3Final || r1Final == r3Final -> 1.5
                                else -> 0.0
                            }
                            val won = mult > 0.0
                            val payout = if (won) (playAmount * mult).roundToLong() else 0L
                            val outcome = if (won) RoundOutcome.WIN else RoundOutcome.LOSS
                            lastOutcome = outcome
                            lastMult = mult
                            lastMessage = if (won) {
                                if (mult > 2.0) "TRIPLE ${r1Final.label}! Won +${formatTokens(payout - playAmount)} tokens!"
                                else "Pair match! Won +${formatTokens(payout - playAmount)} tokens."
                            } else {
                                "No match this spin (${r1Final.label} • ${r2Final.label} • ${r3Final.label})."
                            }
                            if (hapticsEnabled && won) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (won) sounds.playWin(soundEnabled) else sounds.playLoss(soundEnabled)
                            spinning = false
                            onRecordRound(
                                GameType.SLOTS,
                                playAmount,
                                mult,
                                payout,
                                outcome,
                                "${r1Final.label} • ${r2Final.label} • ${r3Final.label}"
                            )
                        }
                    }
                )
            }
        }

        // Paytable card
        GlassCard(contentPadding = 14.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("PAYTABLE (3× MATCH)", style = MaterialTheme.typography.labelSmall, color = VeloraTextMuted)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SlotSymbol.entries.take(3).forEach { sym ->
                        PaytableChip(sym, Modifier.weight(1f))
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SlotSymbol.entries.drop(3).forEach { sym ->
                        PaytableChip(sym, Modifier.weight(1f))
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SlotReelBox(symbol: SlotSymbol, highlight: Boolean, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.height(116.dp),
        shape = RoundedCornerShape(16.dp),
        color = VeloraSurfaceElevated,
        border = BorderStroke(
            width = if (highlight) 2.dp else 1.dp,
            color = if (highlight) VeloraWin else symbol.color.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = symbol.icon,
                contentDescription = symbol.label,
                tint = symbol.color,
                modifier = Modifier.size(44.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = symbol.label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = VeloraTextPrimary
            )
        }
    }
}

@Composable
private fun PaytableChip(symbol: SlotSymbol, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = VeloraObsidian,
        border = BorderStroke(1.dp, VeloraBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(symbol.icon, contentDescription = null, tint = symbol.color, modifier = Modifier.size(16.dp))
            Spacer(Modifier.padding(2.dp))
            Text(
                text = "${symbol.tripleMult.toInt()}x",
                style = MaterialTheme.typography.labelMedium,
                color = VeloraTextPrimary
            )
        }
    }
}

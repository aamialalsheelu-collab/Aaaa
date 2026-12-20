package com.example.ui.games

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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

private data class PlayingCard(val rank: String, val suit: String, val value: Int, val isAccent: Boolean)

private fun buildDeck(): MutableList<PlayingCard> {
    val suits = listOf("♠" to false, "♥" to true, "♦" to true, "♣" to false)
    val ranks = listOf(
        "A" to 11, "2" to 2, "3" to 3, "4" to 4, "5" to 5, "6" to 6,
        "7" to 7, "8" to 8, "9" to 9, "10" to 10, "J" to 10, "Q" to 10, "K" to 10
    )
    return suits.flatMap { (suit, accent) ->
        ranks.map { (rank, value) -> PlayingCard(rank, suit, value, accent) }
    }.shuffled().toMutableList()
}

private fun handValue(cards: List<PlayingCard>): Int {
    var total = cards.sumOf { it.value }
    var aces = cards.count { it.rank == "A" }
    while (total > 21 && aces > 0) {
        total -= 10
        aces--
    }
    return total
}

@Composable
fun BlackjackGameScreen(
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
    var activeStake by remember { mutableLongStateOf(0L) }
    var deck by remember { mutableStateOf(buildDeck()) }
    val playerHand = remember { mutableStateListOf<PlayingCard>() }
    val dealerHand = remember { mutableStateListOf<PlayingCard>() }
    var inRound by remember { mutableStateOf(false) }
    var revealDealer by remember { mutableStateOf(false) }
    var lastOutcome by remember { mutableStateOf<RoundOutcome?>(null) }
    var lastMessage by remember { mutableStateOf("") }
    var lastMult by remember { mutableDoubleStateOf(0.0) }

    fun drawCard(): PlayingCard {
        if (deck.size < 8) deck = buildDeck()
        return deck.removeAt(0)
    }

    fun settleRound(outcome: RoundOutcome, mult: Double, msg: String, summary: String) {
        val payout = (activeStake * mult).roundToLong()
        inRound = false
        revealDealer = true
        lastOutcome = outcome
        lastMult = mult
        lastMessage = msg
        if (hapticsEnabled && outcome == RoundOutcome.WIN) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        when (outcome) {
            RoundOutcome.WIN -> sounds.playWin(soundEnabled)
            RoundOutcome.LOSS -> sounds.playLoss(soundEnabled)
            RoundOutcome.PUSH -> sounds.playTap(soundEnabled)
        }
        onRecordRound(GameType.BLACKJACK, activeStake, mult, payout, outcome, summary)
    }

    fun startDeal() {
        if (inRound || suspended || balance < playAmount || playAmount < 10L) return
        if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        sounds.playTap(soundEnabled)
        activeStake = playAmount
        deck = buildDeck()
        playerHand.clear()
        dealerHand.clear()
        playerHand.add(drawCard())
        dealerHand.add(drawCard())
        playerHand.add(drawCard())
        dealerHand.add(drawCard())
        inRound = true
        revealDealer = false
        lastOutcome = null

        val pTotal = handValue(playerHand)
        val dTotal = handValue(dealerHand)
        if (pTotal == 21) {
            if (dTotal == 21) {
                settleRound(RoundOutcome.PUSH, 1.0, "Double Blackjack — Push! Stake returned.", "Player 21 vs Dealer 21")
            } else {
                val profit = ((activeStake * 2.5).roundToLong() - activeStake)
                settleRound(RoundOutcome.WIN, 2.5, "ROYAL BLACKJACK! Won +${formatTokens(profit)} tokens!", "Blackjack 21 vs $dTotal")
            }
        }
    }

    fun dealerStand() {
        if (!inRound) return
        revealDealer = true
        scope.launch {
            while (handValue(dealerHand) < 17) {
                delay(320L)
                dealerHand.add(drawCard())
            }
            val p = handValue(playerHand)
            val d = handValue(dealerHand)
            when {
                d > 21 -> {
                    settleRound(RoundOutcome.WIN, 2.0, "Dealer busts ($d)! You won +${formatTokens(activeStake)}.", "Player $p vs Dealer Bust $d")
                }
                p > d -> {
                    settleRound(RoundOutcome.WIN, 2.0, "You beat the dealer $p to $d! +${formatTokens(activeStake)}.", "Player $p vs Dealer $d")
                }
                p == d -> {
                    settleRound(RoundOutcome.PUSH, 1.0, "Push at $p! Tokens returned.", "Push $p vs $d")
                }
                else -> {
                    settleRound(RoundOutcome.LOSS, 0.0, "Dealer wins $d to $p.", "Player $p vs Dealer $d")
                }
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
            title = config.title.ifBlank { "Royal 21" },
            subtitle = "TABLE CARD GAME",
            balance = balance,
            onBack = onBack,
            onBonusClick = onBonusClick
        )

        // Felt table obsidian surface
        GlassCard(borderColor = VeloraPurple.copy(alpha = 0.45f), contentPadding = 18.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.radialGradient(listOf(Color(0xFF1F133B), VeloraObsidian)),
                        RoundedCornerShape(16.dp)
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Dealer section
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val dealerLabel = when {
                        dealerHand.isEmpty() -> "DEALER"
                        revealDealer -> "DEALER • ${handValue(dealerHand)}"
                        else -> "DEALER • ${dealerHand.first().value}+"
                    }
                    Text(dealerLabel, style = MaterialTheme.typography.labelMedium, color = VeloraLavender)
                    Spacer(Modifier.height(10.dp))
                    if (dealerHand.isEmpty()) {
                        CardPlaceholderRow()
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            dealerHand.forEachIndexed { idx, card ->
                                CardView(card = card, faceDown = idx == 1 && !revealDealer)
                            }
                        }
                    }
                }

                // Table divider
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = VeloraSurfaceElevated,
                    border = BorderStroke(1.dp, VeloraBorder)
                ) {
                    Text(
                        text = "BLACKJACK PAYS 2.5×",
                        style = MaterialTheme.typography.labelSmall,
                        color = VeloraTextMuted,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                }

                // Player section
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val playerLabel = if (playerHand.isEmpty()) "YOU" else "YOU • ${handValue(playerHand)}"
                    Text(playerLabel, style = MaterialTheme.typography.labelMedium, color = VeloraTextPrimary)
                    Spacer(Modifier.height(10.dp))
                    if (playerHand.isEmpty()) {
                        CardPlaceholderRow()
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            playerHand.forEach { card ->
                                CardView(card = card, faceDown = false)
                            }
                        }
                    }
                }
            }
        }

        OutcomeBanner(outcome = lastOutcome, message = lastMessage, multiplier = lastMult)

        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                PlayAmountSelector(
                    amount = playAmount,
                    maxAmount = config.maxPlay,
                    balance = balance,
                    enabled = !inRound,
                    onAmountChange = { playAmount = it }
                )

                if (inRound) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NeonActionButton(
                            text = "HIT",
                            modifier = Modifier.weight(1f),
                            testTag = "blackjack_hit_button",
                            onClick = {
                                if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                playerHand.add(drawCard())
                                val total = handValue(playerHand)
                                if (total > 21) {
                                    settleRound(RoundOutcome.LOSS, 0.0, "Bust at $total! Dealer takes the hand.", "Player Bust $total")
                                } else if (total == 21) {
                                    dealerStand()
                                }
                            }
                        )
                        NeonActionButton(
                            text = "STAND",
                            accentGradient = Brush.horizontalGradient(listOf(VeloraWin, Color(0xFF34D399))),
                            modifier = Modifier.weight(1f),
                            testTag = "blackjack_stand_button",
                            onClick = { dealerStand() }
                        )
                    }
                    if (playerHand.size == 2 && balance >= activeStake * 2L) {
                        NeonActionButton(
                            text = "DOUBLE DOWN (${formatTokens(activeStake * 2L)})",
                            accentGradient = Brush.horizontalGradient(listOf(VeloraViolet, VeloraOrchid)),
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "blackjack_double_button",
                            onClick = {
                                activeStake *= 2L
                                playerHand.add(drawCard())
                                val total = handValue(playerHand)
                                if (total > 21) {
                                    settleRound(RoundOutcome.LOSS, 0.0, "Doubled & busted at $total!", "Double Bust $total")
                                } else {
                                    dealerStand()
                                }
                            }
                        )
                    }
                } else {
                    NeonActionButton(
                        text = "DEAL HAND",
                        enabled = !suspended && config.enabled && balance >= playAmount && playAmount >= 10L,
                        testTag = "blackjack_deal_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { startDeal() }
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun CardPlaceholderRow() {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(2) {
            Surface(
                modifier = Modifier.width(66.dp).height(94.dp),
                shape = RoundedCornerShape(12.dp),
                color = VeloraSurfaceElevated.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, VeloraBorder)
            ) {}
        }
    }
}

@Composable
private fun CardView(card: PlayingCard, faceDown: Boolean) {
    Surface(
        modifier = Modifier.width(66.dp).height(94.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (faceDown) VeloraViolet else Color(0xFF140E26),
        border = BorderStroke(1.5.dp, if (faceDown) VeloraOrchid else if (card.isAccent) VeloraOrchid else VeloraLavender)
    ) {
        if (faceDown) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(VeloraViolet, VeloraPurple))),
                contentAlignment = Alignment.Center
            ) {
                Text("V", style = MaterialTheme.typography.headlineLarge, color = VeloraTextPrimary)
            }
        } else {
            val fg = if (card.isAccent) VeloraOrchid else VeloraTextPrimary
            Column(
                modifier = Modifier.fillMaxSize().padding(8.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(card.rank, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = fg)
                Text(
                    card.suit,
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 26.sp),
                    color = fg,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Text(
                    card.rank,
                    style = MaterialTheme.typography.labelSmall,
                    color = fg.copy(alpha = 0.7f),
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

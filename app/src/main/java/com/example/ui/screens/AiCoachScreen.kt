package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiChatMessage
import com.example.ai.AiResponseState
import com.example.data.GameRound
import com.example.data.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.theme.VeloraBorder
import com.example.ui.theme.VeloraLavender
import com.example.ui.theme.VeloraLoss
import com.example.ui.theme.VeloraLossSoft
import com.example.ui.theme.VeloraOrchid
import com.example.ui.theme.VeloraPurple
import com.example.ui.theme.VeloraSurface
import com.example.ui.theme.VeloraSurfaceElevated
import com.example.ui.theme.VeloraTextMuted
import com.example.ui.theme.VeloraTextPrimary
import com.example.ui.theme.VeloraTextSecondary
import com.example.ui.theme.VeloraViolet
import com.example.ui.theme.VeloraVoid

private data class QuickPrompt(val label: String, val prompt: String, val includeStats: Boolean = false)

private val COACH_QUICK_PROMPTS = listOf(
    QuickPrompt("Analyze my stats", "Analyze my current VELORA stats and suggest which free-play game fits my style.", includeStats = true),
    QuickPrompt("Mines strategy", "Give me a crisp risk-vs-reward strategy for Nebula Mines using 3 or 5 mines."),
    QuickPrompt("Nova Crash tips", "How should I pick auto-cashout targets in Nova Crash to keep sessions fun?"),
    QuickPrompt("Dice odds", "Explain Pulse Dice win chance vs multiplier math simply."),
    QuickPrompt("Royal 21 tips", "Give me the 5 most helpful basic strategy tips for Royal 21 Blackjack."),
    QuickPrompt("Roulette math", "Compare Red/Black vs Zero odds on the single-zero Apex Roulette wheel.")
)

@Composable
fun AiCoachScreen(
    profile: UserProfile,
    history: List<GameRound>,
    messages: List<AiChatMessage>,
    responseState: AiResponseState,
    onSendMessage: (String, Boolean) -> Unit,
    onClearChat: () -> Unit,
    onDismissError: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val isBusy = responseState is AiResponseState.Loading || responseState is AiResponseState.Streaming

    LaunchedEffect(messages.size, responseState) {
        val totalItems = messages.size + if (responseState !is AiResponseState.Idle) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Header bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("ai_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = VeloraTextPrimary
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(VeloraViolet, VeloraOrchid))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = VeloraVoid, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("AI STRATEGY COACH", style = MaterialTheme.typography.titleMedium, color = VeloraTextPrimary)
                    Text("Live odds, tips & stat insights", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = VeloraLavender)
                }
            }
            if (messages.isNotEmpty()) {
                IconButton(onClick = onClearChat, modifier = Modifier.testTag("ai_clear_button")) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear chat", tint = VeloraTextSecondary)
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Quick prompt chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(COACH_QUICK_PROMPTS) { item ->
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50.dp))
                        .clickable(enabled = !isBusy) {
                            onSendMessage(item.prompt, item.includeStats)
                        }
                        .testTag("ai_prompt_${item.label.lowercase().replace(" ", "_")}"),
                    shape = RoundedCornerShape(50.dp),
                    color = VeloraSurfaceElevated,
                    border = BorderStroke(1.dp, VeloraPurple.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                        color = VeloraLavender,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Conversation list
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && responseState is AiResponseState.Idle) {
                item {
                    GlassCard(borderColor = VeloraPurple.copy(alpha = 0.4f), contentPadding = 20.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Welcome, ${profile.displayName}",
                                style = MaterialTheme.typography.titleLarge,
                                color = VeloraTextPrimary
                            )
                            Text(
                                text = "Ask about game rules, fair-edge odds, Mines risk curves, or tap \"Analyze my stats\" for a personalized snapshot based on your ${history.size} recorded rounds.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VeloraTextSecondary
                            )
                            Text(
                                text = "Free-to-play entertainment assistant • No real-money wagering",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = VeloraTextMuted
                            )
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                ChatBubble(isUser = msg.isUser, text = msg.text)
            }

            when (responseState) {
                is AiResponseState.Loading -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = VeloraSurface,
                            border = BorderStroke(1.dp, VeloraPurple.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = VeloraPurple,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text("Thinking...", style = MaterialTheme.typography.bodyMedium, color = VeloraTextSecondary)
                            }
                        }
                    }
                }

                is AiResponseState.Streaming -> {
                    item {
                        ChatBubble(isUser = false, text = responseState.partialText, isStreaming = true)
                    }
                }

                is AiResponseState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = VeloraLossSoft.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, VeloraLoss.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = VeloraLoss)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Unable to respond", style = MaterialTheme.typography.labelLarge, color = VeloraTextPrimary)
                                    Text(responseState.message, style = MaterialTheme.typography.bodySmall, color = VeloraTextSecondary)
                                }
                                TextButton(onClick = onDismissError) {
                                    Text("OK", color = VeloraLavender)
                                }
                            }
                        }
                    }
                }

                AiResponseState.Idle -> Unit
            }
        }

        Spacer(Modifier.height(10.dp))

        // Composer input bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { if (it.length <= 400) draft = it },
                placeholder = { Text("Ask strategy, odds, or stats...", color = VeloraTextMuted) },
                maxLines = 3,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = VeloraSurface,
                    unfocusedContainerColor = VeloraSurface,
                    focusedBorderColor = VeloraPurple,
                    unfocusedBorderColor = VeloraBorder,
                    focusedTextColor = VeloraTextPrimary,
                    unfocusedTextColor = VeloraTextPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_message_input")
            )

            Surface(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !isBusy && draft.isNotBlank()) {
                        val toSend = draft
                        draft = ""
                        onSendMessage(toSend, false)
                    }
                    .testTag("ai_send_button"),
                shape = CircleShape,
                color = if (!isBusy && draft.isNotBlank()) VeloraPurple else VeloraSurfaceElevated,
                border = BorderStroke(1.dp, if (!isBusy && draft.isNotBlank()) VeloraOrchid else VeloraBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send message",
                        tint = if (!isBusy && draft.isNotBlank()) VeloraVoid else VeloraTextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(isUser: Boolean, text: String, isStreaming: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 310.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) VeloraViolet else VeloraSurface,
            border = BorderStroke(
                1.dp,
                if (isUser) VeloraOrchid.copy(alpha = 0.65f) else VeloraBorder
            )
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        lineHeight = 20.sp,
                        fontWeight = if (isUser) FontWeight.Medium else FontWeight.Normal
                    ),
                    color = VeloraTextPrimary
                )
                if (isStreaming) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Streaming…",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = VeloraOrchid
                    )
                }
            }
        }
    }
}

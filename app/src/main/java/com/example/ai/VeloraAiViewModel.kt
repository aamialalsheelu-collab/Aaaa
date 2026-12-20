package com.example.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameRound
import com.example.data.GameType
import com.example.data.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.Locale

private const val TAG = "VeloraAiVM"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String
)

sealed interface AiResponseState {
    data object Idle : AiResponseState
    data object Loading : AiResponseState
    data class Streaming(val partialText: String) : AiResponseState
    data class Error(val message: String) : AiResponseState
}

class VeloraAiViewModel : ViewModel() {

    private val systemPrompt = content {
        text(
            """
            You are the VELORA AI Coach — a sharp, friendly, concise gaming strategist for the VELORA free-to-play arcade app.
            The app includes 6 free-to-play games using virtual tokens only (no real-money wagering or deposits):
            1. Pulse Dice (custom target over/under 5-95, up to 99x multiplier)
            2. Nova Crash (rising multiplier curve, cash out before implosion, auto-cashout presets)
            3. Amethyst Slots (3-reel weighted neon slots, pair pays 1.5x, triple Crown pays 25x)
            4. Royal 21 (Blackjack, natural 21 pays 2.5x, hit/stand/double down)
            5. Apex Roulette (single-zero wheel, Red/Black/Even/Odd 2x, Zero 14x)
            6. Nebula Mines (5x5 grid with 1/3/5/10/15 mines, combinatorial fair edge 0.97)
            Players start with 10,000 free-play tokens and can claim +2,500 daily refill tokens every 24h.
            Keep replies crisp (2-5 short sentences or clean bullet points). Focus on math, odds, game rules, and fun token management.
            Always remind players if asked about money that VELORA is strictly free-to-play for entertainment.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = systemPrompt
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val conversationHistory = mutableListOf<Content>()

    private val _messages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val messages: StateFlow<List<AiChatMessage>> = _messages.asStateFlow()

    private val _responseState = MutableStateFlow<AiResponseState>(AiResponseState.Idle)
    val responseState: StateFlow<AiResponseState> = _responseState.asStateFlow()

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase(Locale.US)
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun buildPlayerContext(profile: UserProfile?, history: List<GameRound>): String {
        if (profile == null) return ""
        val winRate = if (profile.totalRounds > 0) (profile.totalWins * 100.0 / profile.totalRounds) else 0.0
        val gameBreakdown = history
            .groupingBy { GameType.fromRaw(it.gameType).label }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(4)
            .joinToString(", ") { "${it.key}: ${it.value}" }
        return buildString {
            append("[Player Snapshot: Name=${profile.displayName}, Tokens=${profile.tokens}, ")
            append("Rounds=${profile.totalRounds}, Wins=${profile.totalWins}, ")
            append("WinRate=${String.format(Locale.US, "%.1f%%", winRate)}, ")
            append("BestMult=${String.format(Locale.US, "%.2fx", profile.bestMultiplier)}")
            if (gameBreakdown.isNotBlank()) {
                append(", RecentGames=($gameBreakdown)")
            }
            append("]")
        }
    }

    fun sendMessage(
        rawText: String,
        profile: UserProfile?,
        history: List<GameRound>,
        includePlayerContext: Boolean = false
    ) {
        val cleanText = rawText.trim()
        if (cleanText.isEmpty() || _responseState.value is AiResponseState.Loading || _responseState.value is AiResponseState.Streaming) {
            return
        }

        val userMsgId = "u_${System.currentTimeMillis()}"
        _messages.value = _messages.value + AiChatMessage(userMsgId, isUser = true, text = cleanText)
        _responseState.value = AiResponseState.Loading

        val promptForModel = if (includePlayerContext || conversationHistory.isEmpty()) {
            val ctx = buildPlayerContext(profile, history)
            if (ctx.isNotBlank()) "$ctx\n\n$cleanText" else cleanText
        } else {
            cleanText
        }

        viewModelScope.launch {
            try {
                val replyText = runWithFallback { model ->
                    _responseState.value = AiResponseState.Loading
                    val chat = model.startChat(history = conversationHistory.toList())
                    val buffer = StringBuilder()
                    chat.sendMessageStream(promptForModel).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _responseState.value = AiResponseState.Streaming(buffer.toString())
                        }
                    }
                    buffer.toString().trim()
                }

                if (replyText.isNotBlank()) {
                    conversationHistory.add(content("user") { text(promptForModel) })
                    conversationHistory.add(content("model") { text(replyText) })
                    if (conversationHistory.size > 20) {
                        repeat(2) { conversationHistory.removeAt(0) }
                    }
                    _messages.value = _messages.value + AiChatMessage(
                        id = "m_${System.currentTimeMillis()}",
                        isUser = false,
                        text = replyText
                    )
                    _responseState.value = AiResponseState.Idle
                } else {
                    _responseState.value = AiResponseState.Error("Gemini returned an empty response. Please try again.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Coach timed out after fallback attempt", e)
                _responseState.value = AiResponseState.Error("Request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase AI generation failed", e)
                _responseState.value = AiResponseState.Error(
                    e.localizedMessage ?: "Unable to reach VELORA AI Coach right now."
                )
            }
        }
    }

    fun clearConversation() {
        conversationHistory.clear()
        _messages.value = emptyList()
        _responseState.value = AiResponseState.Idle
    }

    fun dismissError() {
        if (_responseState.value is AiResponseState.Error) {
            _responseState.value = AiResponseState.Idle
        }
    }
}

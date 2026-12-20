package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameConfig
import com.example.data.GameRound
import com.example.data.GameType
import com.example.data.SupportTicket
import com.example.data.UserProfile
import com.example.ui.components.formatMultiplier
import com.example.ui.components.formatTokens
import com.example.ui.theme.VeloraBorder
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraLavender
import com.example.ui.theme.VeloraLoss
import com.example.ui.theme.VeloraPurple
import com.example.ui.theme.VeloraSurface
import com.example.ui.theme.VeloraSurfaceElevated
import com.example.ui.theme.VeloraTextMuted
import com.example.ui.theme.VeloraTextPrimary
import com.example.ui.theme.VeloraTextSecondary
import com.example.ui.theme.VeloraVoid
import com.example.ui.theme.VeloraWin
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
internal fun UserInspectorDialog(
    user: UserProfile,
    userRounds: List<GameRound>,
    onDismiss: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }
    val roundFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.US) }
    val winRate = if (user.totalRounds > 0) (user.totalWins * 100.0 / user.totalRounds) else 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VeloraSurface,
        title = { Text(user.displayName, color = VeloraTextPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(user.email.ifBlank { "No email" }, style = MaterialTheme.typography.bodySmall, color = VeloraLavender)
                Text("UID: ${user.userId}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = VeloraTextMuted)
                HorizontalDivider(color = VeloraBorder.copy(alpha = 0.5f))

                ProfileDetailRow("Status", user.status, if (user.status == "ACTIVE") VeloraWin else VeloraLoss)
                ProfileDetailRow("Provider", user.authProvider.ifBlank { "google.com" }, VeloraTextPrimary)
                ProfileDetailRow("Joined", user.createdAt?.toDate()?.let { dateFmt.format(it) } ?: "Today", VeloraTextPrimary)
                ProfileDetailRow("Balance", "${formatTokens(user.tokens)} TKN", VeloraGold)
                ProfileDetailRow("Rounds / Win Rate", "${user.totalRounds} (${String.format(Locale.US, "%.0f%%", winRate)})", VeloraLavender)
                ProfileDetailRow("Best Multiplier", formatMultiplier(user.bestMultiplier), VeloraPurple)

                HorizontalDivider(color = VeloraBorder.copy(alpha = 0.5f))
                Text("GAME HISTORY (${userRounds.size})", style = MaterialTheme.typography.labelSmall, color = VeloraTextMuted)

                if (userRounds.isEmpty()) {
                    Text("No recorded rounds for this user yet.", style = MaterialTheme.typography.bodySmall, color = VeloraTextSecondary)
                } else {
                    userRounds.take(12).forEach { round ->
                        val type = GameType.fromRaw(round.gameType)
                        val ts = round.createdAt?.toDate()?.let { roundFmt.format(it) } ?: "Just now"
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(type.label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = VeloraTextPrimary)
                                Text("${round.summary} • $ts", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = VeloraTextMuted)
                            }
                            Text(
                                text = (if (round.netDelta >= 0) "+" else "") + formatTokens(round.netDelta),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (round.netDelta >= 0) VeloraWin else VeloraLoss
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = VeloraLavender)
            }
        }
    )
}

@Composable
private fun ProfileDetailRow(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = VeloraTextSecondary)
        Text(value, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = valueColor)
    }
}

@Composable
internal fun GameEditorDialog(
    existingGame: GameConfig?,
    nextSortOrder: Long,
    onSave: (GameConfig, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val isNew = existingGame == null
    var gameId by remember(existingGame?.gameId) { mutableStateOf(existingGame?.gameId ?: "") }
    var title by remember(existingGame?.gameId) { mutableStateOf(existingGame?.title ?: "") }
    var category by remember(existingGame?.gameId) { mutableStateOf(existingGame?.category ?: "Originals") }
    var tagline by remember(existingGame?.gameId) { mutableStateOf(existingGame?.tagline ?: "") }
    var thumbnailUrl by remember(existingGame?.gameId) { mutableStateOf(existingGame?.thumbnailUrl ?: "") }
    var badge by remember(existingGame?.gameId) { mutableStateOf(existingGame?.badge ?: if (isNew) "NEW" else "") }
    var maxPlayText by remember(existingGame?.gameId) { mutableStateOf((existingGame?.maxPlay ?: 5_000L).toString()) }
    var sortOrderText by remember(existingGame?.gameId) { mutableStateOf((existingGame?.sortOrder ?: nextSortOrder).toString()) }
    var enabled by remember(existingGame?.gameId) { mutableStateOf(existingGame?.enabled ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VeloraSurface,
        title = { Text(if (isNew) "Add New Game" else "Edit ${existingGame?.gameId}", color = VeloraTextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isNew) {
                    OutlinedTextField(
                        value = gameId,
                        onValueChange = { gameId = it.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '_' }.take(24) },
                        label = { Text("Game ID (e.g. PLINKO)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 40) title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { if (it.length <= 30) category = it },
                    label = { Text("Category (Originals, Slots, Table, Arcade)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tagline,
                    onValueChange = { if (it.length <= 120) tagline = it },
                    label = { Text("Tagline") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = thumbnailUrl,
                    onValueChange = { if (it.length <= 500) thumbnailUrl = it },
                    label = { Text("Thumbnail URL (optional https://)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = badge,
                    onValueChange = { if (it.length <= 24) badge = it },
                    label = { Text("Badge (HOT, LIVE, NEW, VIP)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = maxPlayText,
                        onValueChange = { maxPlayText = it.filter { ch -> ch.isDigit() }.take(6) },
                        label = { Text("Max Play") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sortOrderText,
                        onValueChange = { sortOrderText = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Order") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enabled in Lounge", style = MaterialTheme.typography.bodyMedium, color = VeloraTextPrimary)
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = VeloraVoid,
                            checkedTrackColor = VeloraPurple,
                            uncheckedTrackColor = VeloraSurfaceElevated
                        )
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = (!isNew || gameId.length >= 2) && title.isNotBlank(),
                onClick = {
                    val parsedMax = (maxPlayText.toLongOrNull() ?: 5_000L).coerceIn(10L, 100_000L)
                    val parsedOrder = (sortOrderText.toLongOrNull() ?: nextSortOrder).coerceIn(0L, 100L)
                    val cfg = (existingGame ?: GameConfig()).copy(
                        id = if (isNew) gameId else existingGame!!.gameId,
                        gameId = if (isNew) gameId else existingGame!!.gameId,
                        title = title.trim(),
                        category = category.trim().ifBlank { "Arcade" },
                        tagline = tagline.trim().ifBlank { "Free-to-play arcade experience." },
                        thumbnailUrl = thumbnailUrl.trim(),
                        badge = badge.trim(),
                        maxPlay = parsedMax,
                        sortOrder = parsedOrder,
                        enabled = enabled
                    )
                    onSave(cfg, isNew)
                }
            ) {
                Text(if (isNew) "Add Game" else "Save", color = VeloraWin)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = VeloraTextSecondary)
            }
        }
    )
}

@Composable
internal fun ResolveTicketDialog(
    ticket: SupportTicket,
    onResolve: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var replyDraft by remember(ticket.id) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VeloraSurface,
        title = { Text("Resolve Ticket", color = VeloraTextPrimary) },
        text = {
            OutlinedTextField(
                value = replyDraft,
                onValueChange = { if (it.length <= 400) replyDraft = it },
                label = { Text("Admin Reply") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onResolve(replyDraft) }) {
                Text("Resolve", color = VeloraWin)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = VeloraTextSecondary)
            }
        }
    )
}

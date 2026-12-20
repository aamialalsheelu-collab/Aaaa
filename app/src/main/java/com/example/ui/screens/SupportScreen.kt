package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.SupportTicket
import com.example.data.TicketCategory
import com.example.data.TicketStatus
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonActionButton
import com.example.ui.theme.VeloraBorder
import com.example.ui.theme.VeloraLavender
import com.example.ui.theme.VeloraOrchid
import com.example.ui.theme.VeloraSurface
import com.example.ui.theme.VeloraSurfaceElevated
import com.example.ui.theme.VeloraTextMuted
import com.example.ui.theme.VeloraTextPrimary
import com.example.ui.theme.VeloraTextSecondary
import com.example.ui.theme.VeloraViolet
import com.example.ui.theme.VeloraWin
import com.example.ui.theme.VeloraWinSoft

@Composable
fun SupportScreen(
    tickets: List<SupportTicket>,
    onBack: () -> Unit,
    onSubmitTicket: (String, TicketCategory, String) -> Unit
) {
    BackHandler(onBack = onBack)

    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(TicketCategory.GAMEPLAY) }
    var expandedFaq by remember { mutableStateOf<Int?>(0) }

    val faqs = listOf(
        "Are VELORA games real-money gambling?" to "No. Every game in VELORA uses free-to-play virtual arcade tokens with zero cash value. You cannot deposit, wager, or redeem real money.",
        "How do I get more tokens if my balance runs low?" to "Tap the '+' icon on your token balance pill or open the Lounge to claim a daily +2,500 free-play refill every 24 hours.",
        "How is my account and history protected?" to "Authentication runs via Firebase Auth with Google Sign-In, and Firestore security rules isolate your profile and round ledger to your verified UID."
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = VeloraTextPrimary)
                }
                Column {
                    Text("SUPPORT & HELP", style = MaterialTheme.typography.headlineLarge, color = VeloraTextPrimary)
                    Text("FAQ, ticket submission & admin replies", style = MaterialTheme.typography.bodyMedium, color = VeloraTextSecondary)
                }
            }
        }

        // FAQ Accordion
        item {
            GlassCard(contentPadding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("FREQUENT QUESTIONS", style = MaterialTheme.typography.labelSmall, color = VeloraTextMuted)
                    faqs.forEachIndexed { idx, (q, a) ->
                        val open = expandedFaq == idx
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { expandedFaq = if (open) null else idx },
                            shape = RoundedCornerShape(14.dp),
                            color = VeloraSurfaceElevated,
                            border = BorderStroke(1.dp, if (open) VeloraOrchid.copy(alpha = 0.5f) else VeloraBorder)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        q,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = VeloraTextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        null,
                                        tint = VeloraLavender
                                    )
                                }
                                AnimatedVisibility(visible = open) {
                                    Text(
                                        a,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = VeloraTextSecondary,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Submit new ticket form
        item {
            GlassCard(contentPadding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("SUBMIT A SUPPORT TICKET", style = MaterialTheme.typography.labelSmall, color = VeloraTextMuted)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TicketCategory.entries) { cat ->
                            val selected = category == cat
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50.dp))
                                    .clickable { category = cat },
                                shape = RoundedCornerShape(50.dp),
                                color = if (selected) VeloraViolet else VeloraSurfaceElevated,
                                border = BorderStroke(1.dp, if (selected) VeloraOrchid else VeloraBorder)
                            ) {
                                Text(
                                    cat.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) VeloraTextPrimary else VeloraTextSecondary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { if (it.length <= 80) subject = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { if (it.length <= 600) message = it },
                        label = { Text("Message") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    NeonActionButton(
                        text = "SEND TICKET",
                        enabled = subject.trim().length >= 3 && message.trim().length >= 5,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "submit_ticket_button",
                        onClick = {
                            onSubmitTicket(subject, category, message)
                            subject = ""
                            message = ""
                        }
                    )
                }
            }
        }

        // User ticket history
        if (tickets.isNotEmpty()) {
            item {
                Text("YOUR TICKETS", style = MaterialTheme.typography.labelSmall, color = VeloraTextMuted)
            }
            items(tickets, key = { it.id.ifBlank { it.subject } }) { t ->
                val resolved = t.status == TicketStatus.RESOLVED.name
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = VeloraSurface,
                    border = BorderStroke(1.dp, VeloraBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(t.subject, style = MaterialTheme.typography.titleMedium, color = VeloraTextPrimary)
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = if (resolved) VeloraWinSoft else VeloraSurfaceElevated
                            ) {
                                Text(
                                    t.status,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (resolved) VeloraWin else VeloraLavender,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(t.message, style = MaterialTheme.typography.bodyMedium, color = VeloraTextSecondary)
                        if (t.adminReply.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = VeloraSurfaceElevated,
                                border = BorderStroke(1.dp, VeloraWin.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Admin: ${t.adminReply}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VeloraWin,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(14.dp)) }
    }
}

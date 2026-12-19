package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.device.PendingSocialDraft
import com.example.device.SocialDispatchHistoryItem
import com.example.device.SocialEngagementMetrics
import com.example.device.SocialMediaDispatchManager

private enum class SocialTabMode(val label: String) {
    COMPOSE("Post & Message"),
    ANALYTICS("Social Analyst")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SocialMediaManagerContent(
    connectedPlatforms: List<String>,
    pendingDraft: PendingSocialDraft?,
    dispatchHistory: List<SocialDispatchHistoryItem>,
    socialAiResult: String?,
    socialAiLoading: Boolean,
    dispatchStatusMessage: String?,
    onToggleConnectedPlatform: (String) -> Unit,
    onOpenPlatformApp: (String) -> Unit,
    onGenerateSocialDraft: (platform: String, isDm: Boolean, topic: String, recipient: String) -> Unit,
    onStageForConfirmation: (PendingSocialDraft) -> Unit,
    onConfirmAndDispatch: (PendingSocialDraft) -> Unit,
    onCancelPendingDraft: () -> Unit,
    onRunAnalyticsAudit: (platform: String, metrics: SocialEngagementMetrics, postSummary: String) -> Unit,
    onVoiceCaptureSocial: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var tabMode by rememberSaveable { mutableStateOf(SocialTabMode.COMPOSE) }
    var selectedPlatform by rememberSaveable { mutableStateOf("LinkedIn") }
    var isDirectMessage by rememberSaveable { mutableStateOf(false) }
    var recipient by rememberSaveable { mutableStateOf("") }
    var topicOrDraft by rememberSaveable { mutableStateOf("") }
    var hashtags by rememberSaveable { mutableStateOf("") }

    // Analytics inputs
    var impressionsText by rememberSaveable { mutableStateOf("4500") }
    var likesText by rememberSaveable { mutableStateOf("210") }
    var commentsText by rememberSaveable { mutableStateOf("28") }
    var sharesText by rememberSaveable { mutableStateOf("19") }
    var clicksText by rememberSaveable { mutableStateOf("64") }
    var postNotes by rememberSaveable { mutableStateOf("") }

    val currentMetrics = remember(impressionsText, likesText, commentsText, sharesText, clicksText) {
        SocialEngagementMetrics(
            impressions = impressionsText.toLongOrNull() ?: 0L,
            likes = likesText.toLongOrNull() ?: 0L,
            comments = commentsText.toLongOrNull() ?: 0L,
            shares = sharesText.toLongOrNull() ?: 0L,
            clicks = clicksText.toLongOrNull() ?: 0L
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Connected Accounts Row
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text("Connected Social Accounts", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Tap to connect/toggle channels or launch installed apps. Kairo ALWAYS asks confirmation before posting or messaging.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SocialMediaDispatchManager.supportedPlatforms.forEach { info ->
                            val active = connectedPlatforms.contains(info.displayName)
                            val installed = remember(info.id) {
                                SocialMediaDispatchManager.isPlatformInstalled(context, info)
                            }
                            FilterChip(
                                selected = active,
                                onClick = {
                                    onToggleConnectedPlatform(info.displayName)
                                    selectedPlatform = info.displayName
                                },
                                leadingIcon = if (active) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                label = {
                                    Text(if (installed) "${info.displayName} ✓" else info.displayName)
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SocialTabMode.entries.forEachIndexed { idx, mode ->
                    SegmentedButton(
                        selected = tabMode == mode,
                        onClick = { tabMode = mode },
                        shape = SegmentedButtonDefaults.itemShape(idx, SocialTabMode.entries.size),
                        modifier = Modifier.testTag("social_mode_${mode.name.lowercase()}")
                    ) {
                        Text(mode.label)
                    }
                }
            }
        }

        dispatchStatusMessage?.let { msg ->
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                        Text(msg, color = MaterialTheme.colorScheme.onTertiaryContainer, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        if (tabMode == SocialTabMode.COMPOSE) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SocialMediaDispatchManager.supportedPlatforms, key = { it.id }) { info ->
                        FilterChip(
                            selected = selectedPlatform == info.displayName,
                            onClick = { selectedPlatform = info.displayName },
                            label = { Text(info.displayName) }
                        )
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = !isDirectMessage,
                        onClick = { isDirectMessage = false },
                        label = { Text("Public Post / Thread") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = isDirectMessage,
                        onClick = { isDirectMessage = true },
                        label = { Text("Direct Message / Reply") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (isDirectMessage) {
                item {
                    OutlinedTextField(
                        value = recipient,
                        onValueChange = { recipient = it },
                        label = { Text("Recipient handle, name, or phone (e.g., @client or +234…)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("social_recipient_input")
                    )
                }
            }

            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = topicOrDraft,
                        onValueChange = { topicOrDraft = it },
                        label = {
                            Text(
                                if (isDirectMessage) {
                                    "Message draft or goal (e.g., Confirm tomorrow's consultation)"
                                } else {
                                    "Post topic or final copy (e.g., Launch our AI design service)"
                                }
                            )
                        },
                        minLines = 3,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("social_draft_input")
                    )
                    IconButton(
                        onClick = onVoiceCaptureSocial,
                        modifier = Modifier.testTag("social_voice_button")
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = "Dictate social post or DM")
                    }
                }
            }

            if (!isDirectMessage) {
                item {
                    OutlinedTextField(
                        value = hashtags,
                        onValueChange = { hashtags = it },
                        label = { Text("Hashtags (optional, e.g., #BuildInPublic #AI)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilledTonalButton(
                        onClick = {
                            if (topicOrDraft.isNotBlank()) {
                                onGenerateSocialDraft(selectedPlatform, isDirectMessage, topicOrDraft, recipient)
                            }
                        },
                        enabled = !socialAiLoading && topicOrDraft.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("social_ai_draft_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("AI Polish Draft")
                    }
                    Button(
                        onClick = {
                            val body = topicOrDraft.ifBlank { socialAiResult.orEmpty() }
                            if (body.isNotBlank()) {
                                onStageForConfirmation(
                                    PendingSocialDraft(
                                        platform = selectedPlatform,
                                        isDirectMessage = isDirectMessage,
                                        recipient = recipient.trim(),
                                        content = body.trim(),
                                        hashtags = hashtags.trim()
                                    )
                                )
                            }
                        },
                        enabled = topicOrDraft.isNotBlank() || !socialAiResult.isNullOrBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("social_review_confirm_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Review & Post")
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { onOpenPlatformApp(selectedPlatform) },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Open $selectedPlatform App")
                }
            }
        } else {
            // Social Analyst & Engagement Calculator
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Insights, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Column {
                                Text("Live Engagement Rate Calculator", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Engagement: ${currentMetrics.formattedRate()} · ${currentMetrics.performanceTier()}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = impressionsText,
                                onValueChange = { impressionsText = it.filter(Char::isDigit) },
                                label = { Text("Impressions") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = likesText,
                                onValueChange = { likesText = it.filter(Char::isDigit) },
                                label = { Text("Likes") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = commentsText,
                                onValueChange = { commentsText = it.filter(Char::isDigit) },
                                label = { Text("Comments") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = sharesText,
                                onValueChange = { sharesText = it.filter(Char::isDigit) },
                                label = { Text("Shares") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = clicksText,
                                onValueChange = { clicksText = it.filter(Char::isDigit) },
                                label = { Text("Clicks") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = postNotes,
                            onValueChange = { postNotes = it },
                            label = { Text("Post topic or caption to audit (optional)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { onRunAnalyticsAudit(selectedPlatform, currentMetrics, postNotes) },
                            enabled = !socialAiLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("social_run_analytics_button")
                        ) {
                            Icon(Icons.Default.Analytics, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text("Run Social Analyst Strategy Audit")
                        }
                    }
                }
            }
        }

        if (socialAiLoading) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(vertical = 6.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp))
                    Text("Social Media Analyst is preparing insights & copy…", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }

        socialAiResult?.takeIf { it.isNotBlank() }?.let { result ->
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Social Manager Output", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Text(result, style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { topicOrDraft = result },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("Load into Editor")
                            }
                            Button(
                                onClick = {
                                    onStageForConfirmation(
                                        PendingSocialDraft(
                                            platform = selectedPlatform,
                                            isDirectMessage = isDirectMessage,
                                            recipient = recipient.trim(),
                                            content = result.trim(),
                                            hashtags = hashtags.trim()
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("Confirm & Post")
                            }
                        }
                    }
                }
            }
        }

        if (dispatchHistory.isNotEmpty()) {
            item {
                Text("Confirmed Publishing Log", style = MaterialTheme.typography.titleMedium)
            }
            items(dispatchHistory, key = { it.id }) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${item.platform} · ${item.actionType}${if (item.recipient.isNotBlank()) " → ${item.recipient}" else ""}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(item.preview, style = MaterialTheme.typography.bodyMedium)
                        Text(item.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                    }
                }
            }
        }
    }

    // Mandatory User Confirmation Dialog Before Posting or Sending Any Message
    pendingDraft?.let { draft ->
        var editablePlatform by remember(draft) { mutableStateOf(draft.platform) }
        var editableRecipient by remember(draft) { mutableStateOf(draft.recipient) }
        var editableBody by remember(draft) { mutableStateOf(draft.content) }
        var editableTags by remember(draft) { mutableStateOf(draft.hashtags) }

        AlertDialog(
            onDismissRequest = onCancelPendingDraft,
            title = {
                Text(
                    if (draft.isDirectMessage) {
                        "Confirm Sending Message on $editablePlatform"
                    } else {
                        "Confirm Publishing Post on $editablePlatform"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Kairo never posts or messages without your explicit approval. Review or edit below:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (draft.isDirectMessage) {
                        OutlinedTextField(
                            value = editableRecipient,
                            onValueChange = { editableRecipient = it },
                            label = { Text("Recipient") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = editableBody,
                        onValueChange = { editableBody = it },
                        label = { Text(if (draft.isDirectMessage) "Message" else "Post Content") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!draft.isDirectMessage) {
                        OutlinedTextField(
                            value = editableTags,
                            onValueChange = { editableTags = it },
                            label = { Text("Hashtags (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onConfirmAndDispatch(
                            draft.copy(
                                platform = editablePlatform,
                                recipient = editableRecipient.trim(),
                                content = editableBody.trim(),
                                hashtags = editableTags.trim()
                            )
                        )
                    },
                    enabled = editableBody.isNotBlank(),
                    modifier = Modifier.testTag("social_modal_confirm_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(if (draft.isDirectMessage) "Confirm & Send" else "Confirm & Post")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onCancelPendingDraft,
                    modifier = Modifier.testTag("social_modal_cancel_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("Cancel")
                }
            }
        )
    }
}

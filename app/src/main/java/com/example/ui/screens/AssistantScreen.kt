package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.ShareLocation
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AssistantPersona
import com.example.data.ConversationMessageEntity
import com.example.data.MessageMode
import com.example.data.SupportedLanguage
import com.example.data.VoiceAccentOption
import com.example.device.OfflineCommandRouter
import com.example.device.PendingSocialDraft
import com.example.ui.ActiveTimerState
import com.example.ui.AiUiState
import com.example.ui.AssistantVoiceStatus
import com.example.ui.theme.LocalKairoAppearance

@Composable
fun AssistantScreen(
    assistantName: String,
    customGreeting: String,
    voiceStatus: AssistantVoiceStatus,
    messages: List<ConversationMessageEntity>,
    aiUiState: AiUiState,
    activePersona: AssistantPersona,
    activeLanguage: SupportedLanguage,
    activeAccent: VoiceAccentOption,
    isOnline: Boolean,
    offlineOnlyMode: Boolean,
    isListening: Boolean,
    isSpeaking: Boolean,
    voiceAmplitude: Float,
    partialTranscript: String,
    speechError: String?,
    voiceReplyEnabled: Boolean,
    continuousConversation: Boolean,
    activeTimer: ActiveTimerState?,
    pendingSocialDraft: PendingSocialDraft?,
    onToggleListening: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onToggleVoiceReply: () -> Unit,
    onToggleContinuousConversation: () -> Unit,
    onStopSpeaking: () -> Unit,
    onSpeakMessage: (String) -> Unit,
    onTriggerSos: () -> Unit,
    onOpenVisionTab: () -> Unit,
    onOpenGamesTab: () -> Unit,
    onOpenPersonasTab: () -> Unit,
    onOpenVoiceAccentPicker: () -> Unit,
    onConfirmPendingSocial: (PendingSocialDraft) -> Unit,
    onCancelPendingSocial: () -> Unit,
    onCancelTimer: () -> Unit,
    onClearHistory: () -> Unit,
    onDismissSpeechError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, aiUiState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        // Top Status & Accessibility Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.kairo_brand_logo),
                    contentDescription = "Kairo Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = assistantName.ifBlank { stringResource(R.string.app_name) },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.semantics { heading() }
                    )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val statusColor = when {
                        offlineOnlyMode -> MaterialTheme.colorScheme.secondary
                        isOnline -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.secondary
                    }
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = when {
                            offlineOnlyMode -> stringResource(R.string.status_offline_forced)
                            isOnline -> stringResource(R.string.status_online_gemini)
                            else -> stringResource(R.string.status_offline_ready)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isSpeaking) {
                    IconButton(
                        onClick = onStopSpeaking,
                        modifier = Modifier.testTag("stop_speaking_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = "Stop speaking",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                IconButton(
                    onClick = onToggleVoiceReply,
                    modifier = Modifier.testTag("tts_toggle_button")
                ) {
                    Icon(
                        imageVector = if (voiceReplyEnabled) {
                            Icons.AutoMirrored.Filled.VolumeUp
                        } else {
                            Icons.AutoMirrored.Filled.VolumeOff
                        },
                        contentDescription = if (voiceReplyEnabled) {
                            stringResource(R.string.tts_on_cd)
                        } else {
                            stringResource(R.string.tts_off_cd)
                        },
                        tint = if (voiceReplyEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
                if (messages.isNotEmpty()) {
                    IconButton(
                        onClick = onClearHistory,
                        modifier = Modifier.testTag("clear_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Clear conversation history",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Active Persona, Language & Hands-Free Loop Pills
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .testTag("active_persona_chip")
                        .clickable(onClick = onOpenPersonasTab)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = activePersona.shortTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            item {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (continuousConversation) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier
                        .testTag("continuous_loop_chip")
                        .clickable(onClick = onToggleContinuousConversation)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (continuousConversation) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Text(
                            text = if (continuousConversation) "Hands-Free ON" else "Hands-Free",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (continuousConversation) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
            }
            item {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .testTag("active_language_chip")
                        .clickable(onClick = onOpenVoiceAccentPicker)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (activeAccent.id != "auto") activeAccent.displayName else activeLanguage.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            item {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .testTag("quick_vision_chip")
                        .clickable(onClick = onOpenVisionTab)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = stringResource(R.string.nav_vision),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        // Live In-App Offline Timer Banner
        AnimatedVisibility(visible = activeTimer != null) {
            activeTimer?.let { timer ->
                val progress = if (timer.totalSeconds > 0) {
                    timer.remainingSeconds.toFloat() / timer.totalSeconds.toFloat()
                } else 0f
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag("active_timer_card")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "${timer.label} · ${OfflineCommandRouter.formatDuration(timer.remainingSeconds)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            IconButton(
                                onClick = onCancelTimer,
                                modifier = Modifier.testTag("cancel_timer_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Cancel timer",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                        )
                    }
                }
            }
        }

        // Speech Error Banner
        AnimatedVisibility(visible = speechError != null) {
            speechError?.let { err ->
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissSpeechError) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss speech notice",
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }

        // Pending Social Post / DM Confirmation Card (Triggered via Voice or Social Manager)
        AnimatedVisibility(visible = pendingSocialDraft != null) {
            pendingSocialDraft?.let { draft ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag("assistant_social_confirm_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Confirm ${if (draft.isDirectMessage) "Message" else "Post"} on ${draft.platform}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = draft.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            androidx.compose.material3.Button(
                                onClick = { onConfirmPendingSocial(draft) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(if (draft.isDirectMessage) "Confirm & Send" else "Confirm & Post")
                            }
                            androidx.compose.material3.OutlinedButton(
                                onClick = onCancelPendingSocial,
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("Cancel")
                            }
                        }
                    }
                }
            }
        }

        // Main Center Stage: Voice Orb Empty State OR Conversation Feed
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty()) {
                EmptyVoiceStage(
                    assistantName = assistantName,
                    customGreeting = customGreeting,
                    voiceStatus = voiceStatus,
                    activePersona = activePersona,
                    isListening = isListening,
                    isThinking = aiUiState is AiUiState.Loading || aiUiState is AiUiState.Streaming,
                    isSpeaking = isSpeaking,
                    voiceAmplitude = voiceAmplitude,
                    partialTranscript = partialTranscript,
                    onToggleListening = onToggleListening,
                    onStarterClick = onSendPrompt,
                    onOpenVisionTab = onOpenVisionTab
                )
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        CompactVoiceOrbBanner(
                            assistantName = assistantName,
                            voiceStatus = voiceStatus,
                            isListening = isListening,
                            isThinking = aiUiState is AiUiState.Loading || aiUiState is AiUiState.Streaming,
                            isSpeaking = isSpeaking,
                            voiceAmplitude = voiceAmplitude,
                            partialTranscript = partialTranscript,
                            onToggleListening = onToggleListening
                        )
                    }
                    items(messages, key = { it.id }) { msg ->
                        val isLastAiStreaming = !msg.isUser &&
                            msg.id == messages.lastOrNull()?.id &&
                            aiUiState is AiUiState.Streaming
                        val displayText = if (isLastAiStreaming) {
                            (aiUiState as AiUiState.Streaming).text
                        } else {
                            msg.text
                        }
                        MessageBubbleCard(
                            message = msg,
                            displayText = displayText,
                            isStreaming = isLastAiStreaming,
                            onSpeak = { onSpeakMessage(displayText) }
                        )
                    }
                }
            }
        }

        // Quick Offline Action Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 6.dp)
        ) {
            item {
                AssistChip(
                    onClick = onTriggerSos,
                    label = { Text("SOS Location") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.ShareLocation,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("quick_chip_sos")
                )
            }
            item {
                AssistChip(
                    onClick = { onSendPrompt("Play focus music") },
                    label = { Text("Music") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("quick_chip_music")
                )
            }
            item {
                AssistChip(
                    onClick = onOpenGamesTab,
                    label = { Text("Games") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.SportsEsports,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("quick_chip_games")
                )
            }
            item {
                AssistChip(
                    onClick = { onSendPrompt("Turn on flashlight") },
                    label = { Text("Flashlight") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.FlashlightOn,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("quick_chip_flashlight")
                )
            }
            item {
                AssistChip(
                    onClick = { onSendPrompt("What is my battery level?") },
                    label = { Text("Battery") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.OfflineBolt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("quick_chip_battery")
                )
            }
            item {
                AssistChip(
                    onClick = { onSendPrompt("Set a 2 minute timer") },
                    label = { Text("2m Timer") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("quick_chip_timer")
                )
            }
            items(activePersona.starterPrompts.take(2)) { suggestion ->
                AssistChip(
                    onClick = { onSendPrompt(suggestion) },
                    label = {
                        Text(
                            text = suggestion,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        // Bottom Voice + Text Command Dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledIconButton(
                onClick = onToggleListening,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = if (isListening) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    contentColor = if (isListening) {
                        MaterialTheme.colorScheme.onSecondary
                    } else {
                        MaterialTheme.colorScheme.onPrimary
                    }
                ),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("mic_button")
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Default.GraphicEq else Icons.Default.Mic,
                    contentDescription = if (isListening) {
                        stringResource(R.string.mic_stop_cd)
                    } else {
                        stringResource(R.string.mic_start_cd)
                    }
                )
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.input_placeholder),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(26.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (inputText.isNotBlank()) {
                            onSendPrompt(inputText)
                            inputText = ""
                        }
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("prompt_input")
            )

            FilledIconButton(
                onClick = {
                    if (inputText.isNotBlank()) {
                        onSendPrompt(inputText)
                        inputText = ""
                    }
                },
                enabled = inputText.isNotBlank(),
                modifier = Modifier
                    .size(52.dp)
                    .testTag("send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = stringResource(R.string.send_cd)
                )
            }
        }
    }
}

@Composable
private fun EmptyVoiceStage(
    assistantName: String,
    customGreeting: String,
    voiceStatus: AssistantVoiceStatus,
    activePersona: AssistantPersona,
    isListening: Boolean,
    isThinking: Boolean,
    isSpeaking: Boolean,
    voiceAmplitude: Float,
    partialTranscript: String,
    onToggleListening: () -> Unit,
    onStarterClick: (String) -> Unit,
    onOpenVisionTab: () -> Unit
) {
    LazyColumn(
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KairoVoiceOrb(
                    isListening = isListening,
                    isThinking = isThinking,
                    isSpeaking = isSpeaking,
                    voiceStatus = voiceStatus,
                    voiceAmplitude = voiceAmplitude,
                    onClick = onToggleListening,
                    modifier = Modifier.size(196.dp)
                )
                VoiceStatusPill(voiceStatus = voiceStatus)
            }
        }
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                Text(
                    text = when {
                        isListening && partialTranscript.isNotBlank() -> "\"$partialTranscript\""
                        isListening -> stringResource(R.string.listening_now)
                        isThinking -> stringResource(R.string.thinking_now)
                        isSpeaking -> stringResource(R.string.speaking_now)
                        customGreeting.isNotBlank() -> customGreeting
                        else -> "${assistantName.ifBlank { "Kairo" }} · ${activePersona.name}"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${activePersona.roleSummary} Say \"Hey ${assistantName.ifBlank { "Kairo" }}...\" to start.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            Card(
                onClick = onOpenVisionTab,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .testTag("empty_vision_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Visibility,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Vision Eye · Accessible Sight",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Point camera to hear hazards, surroundings, or printed text read aloud.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        items(activePersona.starterPrompts) { prompt ->
            Surface(
                onClick = { onStarterClick(prompt) },
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
            ) {
                Text(
                    text = prompt,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun CompactVoiceOrbBanner(
    assistantName: String,
    voiceStatus: AssistantVoiceStatus,
    isListening: Boolean,
    isThinking: Boolean,
    isSpeaking: Boolean,
    voiceAmplitude: Float,
    partialTranscript: String,
    onToggleListening: () -> Unit
) {
    Surface(
        onClick = onToggleListening,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isListening) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("compact_voice_banner")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KairoVoiceOrb(
                isListening = isListening,
                isThinking = isThinking,
                isSpeaking = isSpeaking,
                voiceStatus = voiceStatus,
                voiceAmplitude = voiceAmplitude,
                onClick = onToggleListening,
                modifier = Modifier.size(56.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when {
                            isListening && partialTranscript.isNotBlank() -> partialTranscript
                            isListening -> stringResource(R.string.listening_now)
                            isThinking -> stringResource(R.string.thinking_now)
                            isSpeaking -> stringResource(R.string.speaking_now)
                            else -> "Speak with ${assistantName.ifBlank { "Kairo" }}"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    VoiceStatusPill(voiceStatus = voiceStatus)
                }
                Text(
                    text = "Offline controls + global/native Gemini reasoning",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun VoiceStatusPill(voiceStatus: AssistantVoiceStatus) {
    val pillColor = when (voiceStatus) {
        AssistantVoiceStatus.IDLE -> MaterialTheme.colorScheme.surfaceVariant
        AssistantVoiceStatus.LISTENING -> MaterialTheme.colorScheme.primaryContainer
        AssistantVoiceStatus.PROCESSING -> MaterialTheme.colorScheme.secondaryContainer
        AssistantVoiceStatus.SPEAKING -> MaterialTheme.colorScheme.tertiaryContainer
        AssistantVoiceStatus.EXECUTING_TASK -> MaterialTheme.colorScheme.primaryContainer
        AssistantVoiceStatus.WAITING_CONFIRMATION -> MaterialTheme.colorScheme.errorContainer
    }
    val textColor = when (voiceStatus) {
        AssistantVoiceStatus.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
        AssistantVoiceStatus.LISTENING -> MaterialTheme.colorScheme.onPrimaryContainer
        AssistantVoiceStatus.PROCESSING -> MaterialTheme.colorScheme.onSecondaryContainer
        AssistantVoiceStatus.SPEAKING -> MaterialTheme.colorScheme.onTertiaryContainer
        AssistantVoiceStatus.EXECUTING_TASK -> MaterialTheme.colorScheme.onPrimaryContainer
        AssistantVoiceStatus.WAITING_CONFIRMATION -> MaterialTheme.colorScheme.onErrorContainer
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = pillColor,
        modifier = Modifier.testTag("voice_status_pill")
    ) {
        Text(
            text = voiceStatus.label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun KairoVoiceOrb(
    isListening: Boolean,
    isThinking: Boolean,
    isSpeaking: Boolean,
    voiceStatus: AssistantVoiceStatus = AssistantVoiceStatus.IDLE,
    voiceAmplitude: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalKairoAppearance.current.reducedMotion
    val pulse = if (reducedMotion) {
        1.0f
    } else {
        val infiniteTransition = rememberInfiniteTransition(label = "orbPulse")
        val animated by infiniteTransition.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (isListening) 650 else 1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "orbScale"
        )
        animated
    }

    val ringColor = when {
        voiceStatus == AssistantVoiceStatus.WAITING_CONFIRMATION -> MaterialTheme.colorScheme.error
        voiceStatus == AssistantVoiceStatus.EXECUTING_TASK -> MaterialTheme.colorScheme.tertiary
        isListening -> MaterialTheme.colorScheme.secondary
        isSpeaking -> MaterialTheme.colorScheme.tertiary
        isThinking -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("voice_orb_button")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val baseRadius = size.minDimension / 2f
            val reactiveBoost = if (isListening) voiceAmplitude * 0.14f else 0f
            val outerRadius = baseRadius * (0.86f * pulse + reactiveBoost).coerceAtMost(0.98f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ringColor.copy(alpha = 0.34f),
                        Color.Transparent
                    ),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = outerRadius
                ),
                radius = outerRadius
            )
            drawCircle(
                color = ringColor.copy(alpha = 0.55f),
                radius = outerRadius * 0.86f,
                style = Stroke(width = 3.dp.toPx())
            )
        }
        Image(
            painter = painterResource(id = R.drawable.kairo_brand_logo),
            contentDescription = stringResource(R.string.tap_to_speak),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize(0.74f)
                .clip(CircleShape)
                .alpha(if (isListening || isThinking || isSpeaking) 1f else 0.9f)
        )
    }
}

@Composable
private fun MessageBubbleCard(
    message: ConversationMessageEntity,
    displayText: String,
    isStreaming: Boolean,
    onSpeak: () -> Unit
) {
    val isUser = message.isUser
    val mode = runCatching { MessageMode.valueOf(message.mode) }.getOrDefault(MessageMode.GEMINI_AI)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = when {
                    isUser -> MaterialTheme.colorScheme.primaryContainer
                    mode == MessageMode.SYSTEM_GUARDRAIL -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surface
                }
            ),
            border = if (!isUser) {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            } else null,
            shape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 20.dp,
                bottomStart = if (isUser) 20.dp else 6.dp,
                bottomEnd = if (isUser) 6.dp else 20.dp
            ),
            modifier = Modifier.widthIn(max = 560.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (!isUser) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                    ) {
                        val (badgeLabel, badgeColor, badgeIcon) = when (mode) {
                            MessageMode.OFFLINE_COMMAND -> Triple(
                                "OFFLINE COMMAND",
                                MaterialTheme.colorScheme.secondary,
                                Icons.Default.OfflineBolt
                            )
                            MessageMode.VISION_EYE -> Triple(
                                "VISION EYE",
                                MaterialTheme.colorScheme.tertiary,
                                Icons.Default.Visibility
                            )
                            MessageMode.SYSTEM_GUARDRAIL -> Triple(
                                "PRIVACY GUARD",
                                MaterialTheme.colorScheme.error,
                                Icons.Default.Shield
                            )
                            MessageMode.GEMINI_AI -> Triple(
                                if (isStreaming) "GEMINI STREAMING" else "GEMINI AI",
                                MaterialTheme.colorScheme.primary,
                                Icons.Default.AutoAwesome
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = badgeIcon,
                                contentDescription = null,
                                tint = badgeColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = badgeColor
                            )
                        }

                        IconButton(
                            onClick = onSpeak,
                            modifier = Modifier.testTag("replay_tts_${message.id}")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Read reply aloud",
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Text(
                    text = displayText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = when {
                        isUser -> MaterialTheme.colorScheme.onPrimaryContainer
                        mode == MessageMode.SYSTEM_GUARDRAIL -> MaterialTheme.colorScheme.onErrorContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
            }
        }
    }
}

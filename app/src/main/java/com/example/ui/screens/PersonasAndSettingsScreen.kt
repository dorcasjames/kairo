package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonPin
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.AssistantPersona
import com.example.data.AuditLogEntity
import com.example.data.CloudSyncUiState
import com.example.data.KairoSettingsState
import com.example.data.LinkedDevice
import com.example.data.PersonaCatalog
import com.example.ui.theme.AccentColorOption
import com.example.ui.theme.AnimationPreferenceOption
import com.example.ui.theme.BackgroundStyleOption
import com.example.ui.theme.TextSizeOption
import com.example.ui.theme.ThemeModeOption
import com.example.ui.theme.UiDensityOption
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PersonasAndSettingsScreen(
    personas: List<AssistantPersona>,
    settings: KairoSettingsState,
    auditLogs: List<AuditLogEntity>,
    signedInEmail: String?,
    authBusy: Boolean,
    authFeedback: String?,
    linkedDevicesState: CloudSyncUiState<List<LinkedDevice>>,
    accountActionBusy: Boolean,
    accountActionFeedback: String?,
    onSaveAssistantIdentity: (name: String, greeting: String, style: String) -> Unit,
    onUpdateAppearance: (
        ThemeModeOption?,
        AccentColorOption?,
        BackgroundStyleOption?,
        TextSizeOption?,
        AnimationPreferenceOption?,
        UiDensityOption?
    ) -> Unit,
    onClearAuditLogs: () -> Unit,
    onTestWakePhrase: (String) -> Unit,
    onGoogleSignIn: () -> Unit,
    onGoogleSignOut: () -> Unit,
    onLinkThisDevice: () -> Unit,
    onAddNamedDevice: (String, String) -> Unit,
    onToggleDeviceStatus: (String, String) -> Unit,
    onRemoveDevice: (String) -> Unit,
    onDeleteAccount: () -> Unit,
    onSelectPersona: (String) -> Unit,
    onCreateCustomPersona: (String, String, String) -> Unit,
    onDeleteCustomPersona: (String) -> Unit,
    onOpenVoiceAndAccentPicker: () -> Unit,
    onSetBootReady: (Boolean) -> Unit,
    onSetContinuousConversation: (Boolean) -> Unit,
    onSetVisionAutoSpeak: (Boolean) -> Unit,
    onUpdateScope: (Boolean?, Boolean?, Boolean?, Boolean?, Boolean?) -> Unit,
    onEditProfileSignUp: () -> Unit,
    onSaveOwnerVoiceLock: (String, Boolean) -> Unit,
    onLockKairoNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showCustomPersonaDialog by remember { mutableStateOf(false) }
    var showVoiceLockDialog by remember { mutableStateOf(false) }
    var showAddDeviceDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showIdentityDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) onSetBootReady(true)
        }
    )

    val activeLanguage = PersonaCatalog.findLanguage(settings.languageCode, settings.customLanguageName)
    val activeAccent = PersonaCatalog.findAccent(settings.voiceAccentId, settings.customAccentName)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "Profile, Specialists & Privacy",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = "Tailor your profile, switch specialist characters, select any global/native language, and manage owner voice lock.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Tailored User Sign-Up Profile Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Column {
                                Text(
                                    text = settings.userName.ifBlank { "Guest Profile" },
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = settings.userOccupation.ifBlank { "Tap Edit to tailor needs, hobbies & career" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onEditProfileSignUp,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Tailor")
                        }
                    }
                    if (settings.userCareerFocus.isNotBlank() || settings.userHobbies.isNotEmpty()) {
                        Text(
                            text = buildString {
                                if (settings.userCareerFocus.isNotBlank()) append("Career: ${settings.userCareerFocus}")
                                if (settings.userHobbies.isNotEmpty()) {
                                    if (isNotEmpty()) append(" · ")
                                    append("Hobbies: ${settings.userHobbies.joinToString(", ")}")
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Customizable Assistant Identity Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Assistant Identity · ${settings.assistantName}", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Style: ${settings.communicationStyle} · Wake phrase: \"Hey ${settings.assistantName}...\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { showIdentityDialog = true },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("customize_identity_button")
                        ) {
                            Text("Customize")
                        }
                    }
                    if (settings.customGreeting.isNotBlank()) {
                        Text(
                            text = "Greeting: \"${settings.customGreeting}\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    FilledTonalButton(
                        onClick = { onTestWakePhrase("Hey ${settings.assistantName}, what is my battery level?") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("test_wake_phrase_button")
                    ) {
                        Text("Test Wake Name (\"Hey ${settings.assistantName}...\")")
                    }
                }
            }
        }

        // Appearance & Themes Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Column {
                            Text("Appearance & Themes", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "4 theme modes, Midnight Navy/Light palette, accents, text size & motion.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text("Theme Mode", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ThemeModeOption.entries) { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onUpdateAppearance(mode, null, null, null, null, null) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                            )
                        }
                    }

                    Text("Accent Color", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AccentColorOption.entries) { accentOpt ->
                            FilterChip(
                                selected = settings.accentColor == accentOpt,
                                onClick = { onUpdateAppearance(null, accentOpt, null, null, null, null) },
                                label = { Text(accentOpt.label) },
                                modifier = Modifier.testTag("accent_${accentOpt.name.lowercase()}")
                            )
                        }
                    }

                    Text("Dark Background Style", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(BackgroundStyleOption.entries) { bgOpt ->
                            FilterChip(
                                selected = settings.backgroundStyle == bgOpt,
                                onClick = { onUpdateAppearance(null, null, bgOpt, null, null, null) },
                                label = { Text(bgOpt.label) }
                            )
                        }
                    }

                    Text("Text Size", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TextSizeOption.entries) { sizeOpt ->
                            FilterChip(
                                selected = settings.textSize == sizeOpt,
                                onClick = { onUpdateAppearance(null, null, null, sizeOpt, null, null) },
                                label = { Text(sizeOpt.label) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        AnimationPreferenceOption.entries.forEach { animOpt ->
                            FilterChip(
                                selected = settings.animationPreference == animOpt,
                                onClick = { onUpdateAppearance(null, null, null, null, animOpt, null) },
                                label = { Text(animOpt.label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        UiDensityOption.entries.forEach { densOpt ->
                            FilterChip(
                                selected = settings.uiDensity == densOpt,
                                onClick = { onUpdateAppearance(null, null, null, null, null, densOpt) },
                                label = { Text("${densOpt.label} UI") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Connected Google Account & Multi-Device Sync Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (signedInEmail != null) Icons.Default.CloudDone else Icons.Default.CloudSync,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = if (signedInEmail != null) "Multi-Device Account Sync" else "Add Other Devices (Google Sync)",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = signedInEmail ?: "Sign in with Google to sync profile & add phones, tablets, or desktops.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (signedInEmail != null) {
                            IconButton(onClick = onGoogleSignOut, modifier = Modifier.testTag("google_signout_button")) {
                                Icon(Icons.Default.Logout, contentDescription = "Sign out of Google account")
                            }
                        }
                    }

                    authFeedback?.let { msg ->
                        Text(text = msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    }

                    if (signedInEmail == null) {
                        Button(
                            onClick = onGoogleSignIn,
                            enabled = !authBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("hub_google_signin_button")
                        ) {
                            if (authBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                                Spacer(Modifier.size(8.dp))
                                Text("Signing In…")
                            } else {
                                Text("Sign in with Google & Link Devices")
                            }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            FilledTonalButton(
                                onClick = onLinkThisDevice,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("link_this_device_button")
                            ) {
                                Icon(Icons.Default.Devices, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Link This Device")
                            }
                            OutlinedButton(
                                onClick = { showAddDeviceDialog = true },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("add_other_device_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Add Device")
                            }
                        }

                        when (linkedDevicesState) {
                            is CloudSyncUiState.Loading -> {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp))
                                    Text("Syncing linked devices…", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            is CloudSyncUiState.Error -> {
                                Text(linkedDevicesState.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                            }
                            is CloudSyncUiState.Success -> {
                                val devices = linkedDevicesState.data
                                if (devices.isEmpty()) {
                                    Text(
                                        "No devices linked yet. Tap 'Link This Device' or 'Add Device' above.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    devices.forEach { dev ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(dev.deviceName, style = MaterialTheme.typography.bodyLarge)
                                                Text(
                                                    text = "${dev.platform} · ${dev.status}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (dev.status == "ACTIVE") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            TextButton(onClick = {
                                                val next = if (dev.status == "ACTIVE") "PAUSED" else "ACTIVE"
                                                onToggleDeviceStatus(dev.id, next)
                                            }) {
                                                Text(if (dev.status == "ACTIVE") "Pause" else "Resume")
                                            }
                                            IconButton(onClick = { onRemoveDevice(dev.id) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Remove device")
                                            }
                                        }
                                    }
                                }
                            }
                            CloudSyncUiState.Idle -> Unit
                        }
                    }
                }
            }
        }

        // Owner Voice Passphrase & In-App Lock Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Column {
                                Text("Owner Voice Recognition Lock", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (settings.ownerVoiceLockEnabled && settings.ownerVoicePassphrase.isNotBlank()) {
                                        "Active for Kairo Hub & Memory. Say 'Unlock kairo <phrase>' to unlock."
                                    } else {
                                        "Enroll your owner voice passphrase to lock Kairo's private Hub & commands."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = settings.ownerVoiceLockEnabled,
                            onCheckedChange = { enable ->
                                if (enable && settings.ownerVoicePassphrase.isBlank()) {
                                    showVoiceLockDialog = true
                                } else {
                                    onSaveOwnerVoiceLock(settings.ownerVoicePassphrase, enable)
                                }
                            },
                            modifier = Modifier.testTag("owner_voice_lock_switch")
                        )
                    }
                    Text(
                        text = "Android OS security reserves the system device lockscreen for biometric/PIN hardware; Kairo's voice passphrase secures your in-app Kairo workspace.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showVoiceLockDialog = true },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("enroll_voice_passphrase_button")
                        ) {
                            Text(if (settings.ownerVoicePassphrase.isBlank()) "Enroll Passphrase" else "Update Passphrase")
                        }
                        if (settings.ownerVoiceLockEnabled && settings.ownerVoicePassphrase.isNotBlank()) {
                            Button(
                                onClick = onLockKairoNow,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("lock_kairo_now_button")
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Lock Now")
                            }
                        }
                    }
                }
            }
        }

        // Voice Accent, Clarity & Global Language Card (Changeable anytime)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenVoiceAndAccentPicker)
                        .padding(16.dp)
                        .testTag("language_picker_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column {
                            Text(
                                text = "Voice Accent, Clarity & Language",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Accent: ${activeAccent.displayName} · Lang: ${activeLanguage.displayName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = "Change",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Specialist Characters Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Specialist Characters",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() }
                )
                OutlinedButton(
                    onClick = { showCustomPersonaDialog = true },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("add_custom_persona_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.size(4.dp))
                    Text("Custom")
                }
            }
        }

        items(personas, key = { it.id }) { persona ->
            val selected = persona.id == settings.activePersonaId
            Card(
                onClick = { onSelectPersona(persona.id) },
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ),
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("persona_card_${persona.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = personaIcon(persona.iconKey),
                        contentDescription = null,
                        tint = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(28.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = persona.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        Text(
                            text = persona.roleSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    if (persona.isCustom) {
                        IconButton(onClick = { onDeleteCustomPersona(persona.id) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete custom character"
                            )
                        }
                    } else if (selected) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Active character",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Boot Readiness, Jarvis Continuous Voice & Accessibility Section
        item {
            Text(
                text = "Startup & Voice Flow",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .semantics { heading() }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hands-Free Continuous Conversation", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Automatically re-listen after Kairo finishes speaking for natural back-and-forth dialogue.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.continuousConversation,
                            onCheckedChange = onSetContinuousConversation,
                            modifier = Modifier.testTag("continuous_voice_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PowerSettingsNew,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Column {
                                Text("Ready Immediately on Device Boot", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Posts an instant Speak & Vision Eye quick-launch notification as soon as the device powers on.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = settings.bootReadyEnabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (!granted) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        return@Switch
                                    }
                                }
                                onSetBootReady(enable)
                            },
                            modifier = Modifier.testTag("boot_ready_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Speak Vision Descriptions", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Automatically read camera & photo scenes aloud for blind users.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.visionAutoSpeak,
                            onCheckedChange = onSetVisionAutoSpeak,
                            modifier = Modifier.testTag("vision_autospeak_switch")
                        )
                    }
                }
            }
        }

        // Data Scope & Zero Financial Records Policy
        item {
            Text(
                text = "Data Scope & Financial Exclusion",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .semantics { heading() }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ScopeRow("Camera & Vision Eye", settings.allowCameraScope) {
                        onUpdateScope(it, null, null, null, null)
                    }
                    ScopeRow("Microphone & Voice Dictation", settings.allowMicScope) {
                        onUpdateScope(null, it, null, null, null)
                    }
                    ScopeRow("Device Telemetry & Hardware", settings.allowDeviceTelemetryScope) {
                        onUpdateScope(null, null, it, null, null)
                    }
                    ScopeRow("Persistent Memory & Local Vault", settings.allowLocalVaultScope) {
                        onUpdateScope(null, null, null, it, null)
                    }
                    ScopeRow("Live Location SOS Sharing", settings.allowLocationSosScope) {
                        onUpdateScope(null, null, null, null, it)
                    }

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        modifier = Modifier.testTag("financial_exclusion_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Column {
                                    Text(
                                        text = "Financial Records (Excluded)",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        text = stringResource(R.string.financial_guard_notice),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                            Switch(
                                checked = false,
                                onCheckedChange = null,
                                enabled = false
                            )
                        }
                    }
                }
            }
        }

        // Delete Account & All Data Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = "Delete Account & Data",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    Text(
                        text = "Permanently delete your Kairo profile, linked cloud devices, local memory, notes, tasks, and preferences.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    accountActionFeedback?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    Button(
                        onClick = { showDeleteConfirmDialog = true },
                        enabled = !accountActionBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("delete_account_button")
                    ) {
                        Text(if (accountActionBusy) "Deleting Account & Data…" else "Delete Account & All Data")
                    }
                }
            }
        }

        // Security & Action Audit Log Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Security & Action Audit Log", style = MaterialTheme.typography.titleMedium)
                        }
                        if (auditLogs.isNotEmpty()) {
                            TextButton(onClick = onClearAuditLogs, modifier = Modifier.testTag("clear_audit_logs_button")) {
                                Text("Clear")
                            }
                        }
                    }
                    if (auditLogs.isEmpty()) {
                        Text(
                            text = "No audited actions yet. Key events (alarms, social confirmations, memory edits, account sync) appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        auditLogs.take(12).forEach { log ->
                            val timeStr = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(log.timestamp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${log.action} (${log.status})", style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        text = log.details,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = timeStr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Universal Platform & Device Integration Matrix Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Platform & Capability Transparency",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "• Android 9 (API 28)+ Phones, Tablets, Foldables & ChromeOS/Desktop (This Build): Broadly compatible (minSdk 24+) with resizable multi-window layout, NavigationRail, and Desktop Inspector. Includes Gemini AI, Vision Eye HD, Flashlight, Volume, 13 System Panels, AlarmManager + Reboot Recovery, SOS Share, Watermark-Free Studio, Offline Knowledge & Games.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "• Android OS Security Boundaries: Silent background SMS reading, system lockscreen bypass, and powered-off hardware alarms (unless OEM firmware supports RTC wake) remain restricted by Android.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "• Apple iOS/iPadOS & Native Desktop (Windows, macOS, Linux): Your profile, custom assistant identity, and linked devices sync seamlessly via Google Sign-In & Firestore; native Apple and Windows/macOS/Linux desktop installers require separate native client builds connected to the same Kairo Firebase project.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showCustomPersonaDialog) {
        var name by remember { mutableStateOf("") }
        var summary by remember { mutableStateOf("") }
        var instructions by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCustomPersonaDialog = false },
            title = { Text("Create Custom Character") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Character Name (e.g., Operations Lead)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = summary,
                        onValueChange = { summary = it },
                        label = { Text("Short Role Summary") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = instructions,
                        onValueChange = { instructions = it },
                        label = { Text("Behavior & Task Instructions") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank() && instructions.isNotBlank()) {
                            onCreateCustomPersona(name, summary, instructions)
                            showCustomPersonaDialog = false
                        }
                    }
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomPersonaDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showVoiceLockDialog) {
        var passphrase by remember { mutableStateOf(settings.ownerVoicePassphrase) }
        AlertDialog(
            onDismissRequest = { showVoiceLockDialog = false },
            title = { Text("Enroll Owner Voice Passphrase") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Speak or type a private passphrase (e.g., 'Kairo alpha open'). Only matching spoken/typed phrases unlock Kairo's locked workspace.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = passphrase,
                        onValueChange = { passphrase = it },
                        label = { Text("Owner Passphrase") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (passphrase.isNotBlank()) {
                            onSaveOwnerVoiceLock(passphrase.trim(), true)
                            showVoiceLockDialog = false
                        }
                    }
                ) {
                    Text("Save & Enable")
                }
            },
            dismissButton = {
                TextButton(onClick = { showVoiceLockDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showAddDeviceDialog) {
        var devName by remember { mutableStateOf("") }
        var devPlatform by remember { mutableStateOf("Desktop / Laptop") }
        AlertDialog(
            onDismissRequest = { showAddDeviceDialog = false },
            title = { Text("Add Another Device to Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = devName,
                        onValueChange = { devName = it },
                        label = { Text("Device Name (e.g., Work Laptop, Studio Tablet)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = devPlatform,
                        onValueChange = { devPlatform = it },
                        label = { Text("Platform (Phone, Tablet, Desktop)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (devName.isNotBlank()) {
                            onAddNamedDevice(devName.trim(), devPlatform.trim().ifBlank { "Desktop" })
                            showAddDeviceDialog = false
                        }
                    }
                ) { Text("Link Device") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDeviceDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Delete Account Permanently?") },
            text = {
                Text(
                    "This removes your cloud profile, linked devices, local Knowledge Vault, memories, tasks, and resets Kairo to initial Terms & Consent."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Delete Forever") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showIdentityDialog) {
        var nameInput by remember { mutableStateOf(settings.assistantName) }
        var greetingInput by remember { mutableStateOf(settings.customGreeting) }
        var styleInput by remember { mutableStateOf(settings.communicationStyle) }
        val styles = listOf("Balanced", "Executive Concise", "Warm Conversational", "Technical Deep-Dive")

        AlertDialog(
            onDismissRequest = { showIdentityDialog = false },
            title = { Text("Customize Assistant Identity") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Official app stays Kairo; choose any personal call-name and wake word.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Assistant Name (e.g., Kairo, Nova, Jarvis)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = greetingInput,
                        onValueChange = { greetingInput = it },
                        label = { Text("Custom Greeting (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Communication Style", style = MaterialTheme.typography.labelLarge)
                    styles.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pair.forEach { st ->
                                FilterChip(
                                    selected = styleInput == st,
                                    onClick = { styleInput = st },
                                    label = { Text(st) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveAssistantIdentity(nameInput, greetingInput, styleInput)
                    showIdentityDialog = false
                }) { Text("Save Identity") }
            },
            dismissButton = {
                TextButton(onClick = { showIdentityDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ScopeRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun personaIcon(key: String) = when (key) {
    "rocket_launch" -> Icons.Default.RocketLaunch
    "visibility" -> Icons.Default.Visibility
    "security" -> Icons.Default.Security
    "work" -> Icons.Default.Work
    "analytics" -> Icons.Default.Analytics
    "campaign" -> Icons.Default.Campaign
    "manage_accounts" -> Icons.Default.ManageAccounts
    "health_and_safety" -> Icons.Default.HealthAndSafety
    "palette" -> Icons.Default.Palette
    "share" -> Icons.Default.Share
    "person_pin" -> Icons.Default.PersonPin
    else -> Icons.Default.AutoAwesome
}

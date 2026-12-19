package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AlarmEntity
import com.example.data.AssistantPersona
import com.example.data.AuditLogEntity
import com.example.data.CloudSyncUiState
import com.example.data.EmergencyContactEntity
import com.example.data.KairoSettingsState
import com.example.data.KnowledgeNoteEntity
import com.example.data.LinkedDevice
import com.example.data.MemoryFactEntity
import com.example.data.TaskReminderEntity
import com.example.device.BatteryStatusInfo
import com.example.device.MediaPlaybackState
import com.example.device.StorageUsageInfo
import com.example.device.SystemPanel
import com.example.device.VolumeStatusInfo
import com.example.ui.theme.AccentColorOption
import com.example.ui.theme.AnimationPreferenceOption
import com.example.ui.theme.BackgroundStyleOption
import com.example.ui.theme.TextSizeOption
import com.example.ui.theme.ThemeModeOption
import com.example.ui.theme.UiDensityOption

enum class HubSubTab(val label: String) {
    CONTROLS_TASKS("Tasks & Device"),
    PROFILE_SPECIALISTS("Profile & Lock")
}

@Composable
fun HubScreen(
    isTorchOn: Boolean,
    hasFlashlight: Boolean,
    volumeStatus: VolumeStatusInfo,
    batteryStatus: BatteryStatusInfo,
    settings: KairoSettingsState,
    playbackState: MediaPlaybackState,
    storageInfo: StorageUsageInfo,
    notes: List<KnowledgeNoteEntity>,
    memories: List<MemoryFactEntity>,
    emergencyContacts: List<EmergencyContactEntity>,
    tasks: List<TaskReminderEntity>,
    alarms: List<AlarmEntity>,
    auditLogs: List<AuditLogEntity>,
    batteryOptimizationIgnored: Boolean,
    personas: List<AssistantPersona>,
    signedInEmail: String?,
    authBusy: Boolean,
    authFeedback: String?,
    linkedDevicesState: CloudSyncUiState<List<LinkedDevice>>,
    accountActionBusy: Boolean,
    accountActionFeedback: String?,
    onToggleTorch: (Boolean) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onOpenPanel: (SystemPanel) -> Unit,
    onToggleOfflineOnly: (Boolean) -> Unit,
    onToggleBatterySaver: (Boolean) -> Unit,
    onToggleBackgroundService: (Boolean) -> Unit,
    onCreateTaskReminder: (String, String, Int?) -> String?,
    onToggleTaskCompleted: (Long, Boolean) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onCreateAlarm: (Int, Int, String, String, String, String) -> Unit,
    onToggleAlarm: (AlarmEntity, Boolean) -> Unit,
    onDeleteAlarm: (Long) -> Unit,
    onAddCalendarEvent: (String) -> Unit,
    onOpenBatteryOptimization: () -> Unit,
    onToggleAmbientMusic: () -> Unit,
    onPlayAudioUri: (Uri) -> Unit,
    onSearchVideoStream: (String) -> Unit,
    onCleanStorageCache: () -> Unit,
    onTriggerSos: () -> Unit,
    onAddEmergencyContact: (String, String, String) -> String?,
    onDeleteEmergencyContact: (Long) -> Unit,
    onAddMemory: (String, String) -> String?,
    onUpdateMemory: (Long, String, String) -> String?,
    onDeleteMemory: (Long) -> Unit,
    onClearAllMemories: () -> Unit,
    onRunOfflineCommand: (String) -> Unit,
    onAddNote: (String, String) -> String?,
    onDeleteNote: (Long) -> Unit,
    onImportDocument: (Uri) -> Unit,
    onSaveAssistantIdentity: (String, String, String) -> Unit,
    onUpdateAppearance: (
        ThemeModeOption?,
        AccentColorOption?,
        BackgroundStyleOption?,
        TextSizeOption?,
        AnimationPreferenceOption?,
        UiDensityOption?
    ) -> Unit,
    onClearAuditLogs: () -> Unit,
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
    var activeSubTab by rememberSaveable { mutableStateOf(HubSubTab.CONTROLS_TASKS) }

    Column(modifier = modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            HubSubTab.entries.forEachIndexed { idx, sub ->
                SegmentedButton(
                    selected = activeSubTab == sub,
                    onClick = { activeSubTab = sub },
                    shape = SegmentedButtonDefaults.itemShape(idx, HubSubTab.entries.size),
                    modifier = Modifier.testTag("hub_subtab_${sub.name.lowercase()}")
                ) {
                    Text(sub.label)
                }
            }
        }

        when (activeSubTab) {
            HubSubTab.CONTROLS_TASKS -> ControlsAndVaultScreen(
                isTorchOn = isTorchOn,
                hasFlashlight = hasFlashlight,
                volumeStatus = volumeStatus,
                batteryStatus = batteryStatus,
                offlineOnlyMode = settings.offlineOnlyMode,
                batterySaverMode = settings.batterySaverMode,
                backgroundServiceEnabled = settings.backgroundServiceEnabled,
                playbackState = playbackState,
                storageInfo = storageInfo,
                notes = notes,
                memories = memories,
                emergencyContacts = emergencyContacts,
                tasks = tasks,
                alarms = alarms,
                batteryOptimizationIgnored = batteryOptimizationIgnored,
                onToggleTorch = onToggleTorch,
                onVolumeChange = onVolumeChange,
                onOpenPanel = onOpenPanel,
                onToggleOfflineOnly = onToggleOfflineOnly,
                onToggleBatterySaver = onToggleBatterySaver,
                onToggleBackgroundService = onToggleBackgroundService,
                onCreateTaskReminder = onCreateTaskReminder,
                onToggleTaskCompleted = onToggleTaskCompleted,
                onDeleteTask = onDeleteTask,
                onCreateAlarm = onCreateAlarm,
                onToggleAlarm = onToggleAlarm,
                onDeleteAlarm = onDeleteAlarm,
                onAddCalendarEvent = onAddCalendarEvent,
                onOpenBatteryOptimization = onOpenBatteryOptimization,
                onToggleAmbientMusic = onToggleAmbientMusic,
                onPlayAudioUri = onPlayAudioUri,
                onSearchVideoStream = onSearchVideoStream,
                onCleanStorageCache = onCleanStorageCache,
                onTriggerSos = onTriggerSos,
                onAddEmergencyContact = onAddEmergencyContact,
                onDeleteEmergencyContact = onDeleteEmergencyContact,
                onAddMemory = onAddMemory,
                onUpdateMemory = onUpdateMemory,
                onDeleteMemory = onDeleteMemory,
                onClearAllMemories = onClearAllMemories,
                onRunOfflineCommand = onRunOfflineCommand,
                onAddNote = onAddNote,
                onDeleteNote = onDeleteNote,
                onImportDocument = onImportDocument,
                modifier = Modifier.weight(1f)
            )

            HubSubTab.PROFILE_SPECIALISTS -> PersonasAndSettingsScreen(
                personas = personas,
                settings = settings,
                auditLogs = auditLogs,
                signedInEmail = signedInEmail,
                authBusy = authBusy,
                authFeedback = authFeedback,
                linkedDevicesState = linkedDevicesState,
                accountActionBusy = accountActionBusy,
                accountActionFeedback = accountActionFeedback,
                onSaveAssistantIdentity = onSaveAssistantIdentity,
                onUpdateAppearance = onUpdateAppearance,
                onClearAuditLogs = onClearAuditLogs,
                onTestWakePhrase = onRunOfflineCommand,
                onGoogleSignIn = onGoogleSignIn,
                onGoogleSignOut = onGoogleSignOut,
                onLinkThisDevice = onLinkThisDevice,
                onAddNamedDevice = onAddNamedDevice,
                onToggleDeviceStatus = onToggleDeviceStatus,
                onRemoveDevice = onRemoveDevice,
                onDeleteAccount = onDeleteAccount,
                onSelectPersona = onSelectPersona,
                onCreateCustomPersona = onCreateCustomPersona,
                onDeleteCustomPersona = onDeleteCustomPersona,
                onOpenVoiceAndAccentPicker = onOpenVoiceAndAccentPicker,
                onSetBootReady = onSetBootReady,
                onSetContinuousConversation = onSetContinuousConversation,
                onSetVisionAutoSpeak = onSetVisionAutoSpeak,
                onUpdateScope = onUpdateScope,
                onEditProfileSignUp = onEditProfileSignUp,
                onSaveOwnerVoiceLock = onSaveOwnerVoiceLock,
                onLockKairoNow = onLockKairoNow,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

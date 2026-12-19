package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.ShareLocation
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AlarmEntity
import com.example.data.EmergencyContactEntity
import com.example.data.KnowledgeNoteEntity
import com.example.data.MemoryFactEntity
import com.example.data.TaskReminderEntity
import com.example.device.BatteryStatusInfo
import com.example.device.MediaPlaybackState
import com.example.device.ReminderScheduler
import com.example.device.StorageUsageInfo
import com.example.device.SystemPanel
import com.example.device.VolumeStatusInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ControlsAndVaultScreen(
    isTorchOn: Boolean,
    hasFlashlight: Boolean,
    volumeStatus: VolumeStatusInfo,
    batteryStatus: BatteryStatusInfo,
    offlineOnlyMode: Boolean,
    batterySaverMode: Boolean,
    backgroundServiceEnabled: Boolean,
    playbackState: MediaPlaybackState,
    storageInfo: StorageUsageInfo,
    notes: List<KnowledgeNoteEntity>,
    memories: List<MemoryFactEntity>,
    emergencyContacts: List<EmergencyContactEntity>,
    tasks: List<TaskReminderEntity>,
    alarms: List<AlarmEntity>,
    batteryOptimizationIgnored: Boolean,
    onToggleTorch: (Boolean) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onOpenPanel: (SystemPanel) -> Unit,
    onToggleOfflineOnly: (Boolean) -> Unit,
    onToggleBatterySaver: (Boolean) -> Unit,
    onToggleBackgroundService: (Boolean) -> Unit,
    onCreateTaskReminder: (title: String, details: String, reminderMinutes: Int?) -> String?,
    onToggleTaskCompleted: (Long, Boolean) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onCreateAlarm: (hour: Int, minute: Int, label: String, category: String, recurringRule: String, soundLabel: String) -> Unit,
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
    modifier: Modifier = Modifier
) {
    var showAddNoteDialog by remember { mutableStateOf(false) }
    var noteError by remember { mutableStateOf<String?>(null) }

    var showAddMemoryDialog by remember { mutableStateOf(false) }
    var memoryError by remember { mutableStateOf<String?>(null) }
    var editingMemory by remember { mutableStateOf<MemoryFactEntity?>(null) }

    var showAddContactDialog by remember { mutableStateOf(false) }
    var contactError by remember { mutableStateOf<String?>(null) }

    var showAddTaskDialog by remember { mutableStateOf(false) }
    var taskError by remember { mutableStateOf<String?>(null) }

    var showAddAlarmDialog by remember { mutableStateOf(false) }

    var videoQuery by remember { mutableStateOf("") }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> uri?.let(onImportDocument) }
    )

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> uri?.let(onPlayAudioUri) }
    )

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "Tasks, Controls & Memory",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = "Offline tasks & reminders, background readiness, SOS location, media saver, and Kairo memory.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Offline Tasks & Scheduled Reminders Card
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.TaskAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Offline Tasks & Reminders", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = "${tasks.count { !it.isCompleted }} open · alarms fire offline",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                taskError = null
                                showAddTaskDialog = true
                            },
                            modifier = Modifier.testTag("add_task_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Create task or reminder")
                        }
                    }

                    if (tasks.isEmpty()) {
                        Text(
                            text = "No tasks yet. Tap + or say 'Remind me in 15 minutes to call client'.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        tasks.forEach { task ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(onClick = { onToggleTaskCompleted(task.id, !task.isCompleted) }) {
                                    Icon(
                                        imageVector = if (task.isCompleted) {
                                            Icons.Default.CheckCircle
                                        } else {
                                            Icons.Default.RadioButtonUnchecked
                                        },
                                        contentDescription = if (task.isCompleted) "Mark open" else "Mark completed",
                                        tint = if (task.isCompleted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (task.isCompleted) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    task.dueAtMillis?.let { due ->
                                        val formatted = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(due))
                                        Text(
                                            text = "Reminder: $formatted",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeleteTask(task.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete task")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Advanced Alarms, Schedules & Calendar Integration Card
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Column {
                                Text("Alarms, Wake-Up & Medication", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = "${alarms.count { it.isEnabled }} active · Snooze/Dismiss + Reboot recovery",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = { showAddAlarmDialog = true },
                            modifier = Modifier.testTag("add_alarm_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Create alarm")
                        }
                    }

                    if (alarms.isEmpty()) {
                        Text(
                            text = "No alarms yet. Tap + or say 'Set an alarm for 7:00 am daily' or 'Medication alarm at 9:00 pm'.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        alarms.forEach { alarm ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${ReminderScheduler.formatAlarmTime(alarm.hour, alarm.minute)} · ${alarm.label}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (alarm.isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${alarm.category} · ${alarm.recurringRule} · ${alarm.soundLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Switch(
                                    checked = alarm.isEnabled,
                                    onCheckedChange = { onToggleAlarm(alarm, it) }
                                )
                                IconButton(onClick = { onDeleteAlarm(alarm.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete alarm")
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onAddCalendarEvent("Kairo Scheduled Appointment") },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("calendar_event_button")
                        ) {
                            Icon(Icons.Default.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Calendar Event")
                        }
                        if (!batteryOptimizationIgnored) {
                            FilledTonalButton(
                                onClick = onOpenBatteryOptimization,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("battery_opt_alarms_button")
                            ) {
                                Text("Allow Background")
                            }
                        }
                    }

                    Text(
                        text = "Alarms continue running when Kairo is closed and auto-restore after device reboot. Powered-off alarms require OEM hardware/firmware RTC support and are not guaranteed on standard Android phones.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Emergency SOS Live Location Card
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
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Emergency SOS Live Location",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "Shares a live Google Maps link with your emergency contacts by voice ('Send my location') or tap.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        IconButton(
                            onClick = {
                                contactError = null
                                showAddContactDialog = true
                            },
                            modifier = Modifier.testTag("add_sos_contact_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add emergency contact",
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }

                    if (emergencyContacts.isNotEmpty()) {
                        emergencyContacts.forEach { contact ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${contact.name} (${contact.relation}) · ${contact.phoneNumber}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onDeleteEmergencyContact(contact.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Remove emergency contact",
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "No emergency contacts saved yet—tap + to add one, or send via Share Sheet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                        )
                    }

                    Button(
                        onClick = onTriggerSos,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("sos_location_button")
                    ) {
                        Icon(Icons.Default.ShareLocation, contentDescription = null)
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.sos_button_label))
                    }
                }
            }
        }

        // Music & Storage-Light Video Saver Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Music & Storage-Light Media", style = MaterialTheme.typography.titleLarge)
                        }
                        Text(
                            text = "${storageInfo.totalKb} KB used",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }

                    Text(
                        text = "Now Playing: ${playbackState.trackTitle}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onToggleAmbientMusic,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("ambient_music_button")
                        ) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(if (playbackState.isPlaying) "Stop Audio" else "Focus Audio (0 KB)")
                        }
                        OutlinedButton(
                            onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pick_audio_button")
                        ) {
                            Icon(Icons.Default.LibraryMusic, contentDescription = null)
                            Spacer(Modifier.size(6.dp))
                            Text("Pick Song")
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = videoQuery,
                            onValueChange = { videoQuery = it },
                            label = { Text("Video search (0 storage stream)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = {
                                if (videoQuery.isNotBlank()) {
                                    onSearchVideoStream(videoQuery)
                                }
                            },
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("stream_video_button")
                        ) {
                            Icon(Icons.Default.VideoLibrary, contentDescription = null)
                        }
                    }

                    OutlinedButton(
                        onClick = onCleanStorageCache,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("clean_storage_button")
                    ) {
                        Icon(Icons.Default.CleaningServices, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text("Free Up Kairo Cache & Temp Media")
                    }
                }
            }
        }

        // Offline Mode + Battery Telemetry Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text("Run Kairo in Background", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Keeps Speak & Vision Eye accessible in your status bar while other apps are open.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = backgroundServiceEnabled,
                            onCheckedChange = onToggleBackgroundService,
                            modifier = Modifier.testTag("background_service_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Force Offline Mode", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Keep all commands strictly on-device with zero cloud calls.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = offlineOnlyMode,
                            onCheckedChange = onToggleOfflineOnly,
                            modifier = Modifier.testTag("offline_mode_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Battery Saver Mode (Reduced Power)", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Prevents mic auto-restart loops and minimizes background power drain.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = batterySaverMode,
                            onCheckedChange = onToggleBatterySaver,
                            modifier = Modifier.testTag("battery_saver_switch")
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (batteryStatus.isCharging) {
                                Icons.Default.BatteryChargingFull
                            } else {
                                Icons.Default.BatteryStd
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Text(
                            text = "Battery: ${batteryStatus.levelPercent}% · ${batteryStatus.statusLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Hardware Controls: Flashlight & Media Volume
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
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
                                imageVector = if (isTorchOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                                contentDescription = null,
                                tint = if (isTorchOn) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column {
                                Text("Flashlight", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (hasFlashlight) {
                                        if (isTorchOn) "Active" else "Off"
                                    } else {
                                        "Unavailable on emulator/hardware"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = isTorchOn,
                            onCheckedChange = onToggleTorch,
                            enabled = hasFlashlight,
                            modifier = Modifier.testTag("flashlight_toggle")
                        )
                    }

                    Column {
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
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text("Media Volume", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = "${volumeStatus.percent}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = volumeStatus.percent.toFloat(),
                            onValueChange = { onVolumeChange(it.roundToInt()) },
                            valueRange = 0f..100f,
                            modifier = Modifier.testTag("volume_slider")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilledTonalButton(
                            onClick = { onOpenPanel(SystemPanel.WIFI) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("panel_wifi_button")
                        ) {
                            Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Wi-Fi")
                        }
                        FilledTonalButton(
                            onClick = { onOpenPanel(SystemPanel.BLUETOOTH) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("panel_bluetooth_button")
                        ) {
                            Icon(Icons.Default.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Bluetooth")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onOpenPanel(SystemPanel.DISPLAY) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("panel_display_button")
                        ) {
                            Icon(Icons.Default.Brightness6, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Brightness")
                        }
                        OutlinedButton(
                            onClick = { onOpenPanel(SystemPanel.ALARM) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("panel_alarm_button")
                        ) {
                            Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Alarm")
                        }
                    }

                    Text(
                        text = "Full Device Settings Access",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onOpenPanel(SystemPanel.MAIN_SETTINGS) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("panel_main_settings_button")
                        ) { Text("All Settings") }
                        OutlinedButton(
                            onClick = { onOpenPanel(SystemPanel.MOBILE_DATA) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Mobile Data") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onOpenPanel(SystemPanel.SOUND) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Sound") }
                        OutlinedButton(
                            onClick = { onOpenPanel(SystemPanel.BATTERY) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Battery") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onOpenPanel(SystemPanel.LOCATION) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Location") }
                        OutlinedButton(
                            onClick = { onOpenPanel(SystemPanel.ACCESSIBILITY) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Accessibility") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onOpenPanel(SystemPanel.LANGUAGE_INPUT) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Languages") }
                        OutlinedButton(
                            onClick = { onOpenPanel(SystemPanel.TTS_SETTINGS) },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("panel_tts_settings_button")
                        ) { Text("Voice Packs") }
                    }
                    OutlinedButton(
                        onClick = { onOpenPanel(SystemPanel.APP_PERMISSIONS) },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("panel_app_permissions_button")
                    ) { Text("App Permissions & Storage") }
                }
            }
        }

        // Kairo Long-Term Persistent Memory Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(
                            text = "Kairo Long-Term Memory",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = "Facts Kairo remembers across sessions (${memories.size} saved).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = {
                            memoryError = null
                            showAddMemoryDialog = true
                        },
                        modifier = Modifier.testTag("add_memory_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add memory fact")
                    }
                    if (memories.isNotEmpty()) {
                        IconButton(onClick = onClearAllMemories) {
                            Icon(Icons.Default.Delete, contentDescription = "Clear all memory")
                        }
                    }
                }
            }
        }

        if (memories.isNotEmpty()) {
            items(memories, key = { "mem_${it.id}" }) { mem ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mem.topic.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(text = mem.fact, style = MaterialTheme.typography.bodyLarge)
                        }
                        IconButton(
                            onClick = {
                                memoryError = null
                                editingMemory = mem
                            },
                            modifier = Modifier.testTag("edit_memory_${mem.id}")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit or correct memory")
                        }
                        IconButton(onClick = { onDeleteMemory(mem.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Forget memory")
                        }
                    }
                }
            }
        }

        // Local Knowledge Vault Header & Actions
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Offline Knowledge Vault",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Save business, study, or brand context locally. Financial records are blocked.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        noteError = null
                        showAddNoteDialog = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("add_note_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("Add Note")
                }
                OutlinedButton(
                    onClick = {
                        docPickerLauncher.launch(arrayOf("text/plain", "text/markdown", "text/*"))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("import_doc_button")
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null)
                    Spacer(Modifier.size(6.dp))
                    Text("Import Doc")
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Financial Guardrail Active: Bank accounts, cards, and tax records cannot be saved or accessed.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        if (notes.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("No offline notes yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Tap Add Note or say 'Remember my business goal is launching an AI service' in the Assistant.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = { onRunOfflineCommand("Remember my goal is building an online service business") }
                        ) {
                            Text("Save sample business memory")
                        }
                    }
                }
            }
        } else {
            items(notes, key = { it.id }) { note ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = note.category.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = note.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = note.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onDeleteNote(note.id) },
                            modifier = Modifier.testTag("delete_note_${note.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete note",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddNoteDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddNoteDialog = false },
            title = { Text("Save Offline Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Details (non-financial)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    noteError?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val err = onAddNote(title, body)
                    if (err != null) noteError = err else showAddNoteDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddNoteDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddMemoryDialog) {
        var topic by remember { mutableStateOf("Business") }
        var fact by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddMemoryDialog = false },
            title = { Text("Add to Kairo Memory") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("Topic (e.g., Business, Health, Language)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = fact,
                        onValueChange = { fact = it },
                        label = { Text("Fact to remember (non-financial)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    memoryError?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val err = onAddMemory(topic, fact)
                    if (err != null) memoryError = err else showAddMemoryDialog = false
                }) { Text("Remember") }
            },
            dismissButton = {
                TextButton(onClick = { showAddMemoryDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddContactDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var relation by remember { mutableStateOf("Family") }
        AlertDialog(
            onDismissRequest = { showAddContactDialog = false },
            title = { Text("Add Emergency Contact") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Contact Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = relation,
                        onValueChange = { relation = it },
                        label = { Text("Relationship") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    contactError?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val err = onAddEmergencyContact(name, phone, relation)
                    if (err != null) contactError = err else showAddContactDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddContactDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddTaskDialog) {
        var title by remember { mutableStateOf("") }
        var details by remember { mutableStateOf("") }
        var minutesText by remember { mutableStateOf("15") }
        AlertDialog(
            onDismissRequest = { showAddTaskDialog = false },
            title = { Text("Create Task or Reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Task or reminder title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        label = { Text("Notes (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = minutesText,
                        onValueChange = { minutesText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Remind me in (minutes, blank = no alarm)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    taskError?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val mins = minutesText.toIntOrNull()?.takeIf { it > 0 }
                    val err = onCreateTaskReminder(title, details, mins)
                    if (err != null) taskError = err else showAddTaskDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddTaskDialog = false }) { Text("Cancel") }
            }
        )
    }

    editingMemory?.let { mem ->
        var editTopic by remember(mem.id) { mutableStateOf(mem.topic) }
        var editFact by remember(mem.id) { mutableStateOf(mem.fact) }
        AlertDialog(
            onDismissRequest = { editingMemory = null },
            title = { Text("Inspect & Correct Memory") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editTopic,
                        onValueChange = { editTopic = it },
                        label = { Text("Topic") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editFact,
                        onValueChange = { editFact = it },
                        label = { Text("Fact (non-financial)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    memoryError?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val err = onUpdateMemory(mem.id, editTopic, editFact)
                    if (err != null) memoryError = err else editingMemory = null
                }) { Text("Save Correction") }
            },
            dismissButton = {
                TextButton(onClick = { editingMemory = null }) { Text("Cancel") }
            }
        )
    }

    if (showAddAlarmDialog) {
        var hourText by remember { mutableStateOf("7") }
        var minuteText by remember { mutableStateOf("00") }
        var labelText by remember { mutableStateOf("Morning Wake-Up") }
        var selectedCategory by remember { mutableStateOf("Wake-Up") }
        var selectedRecurring by remember { mutableStateOf("DAILY") }
        var selectedSound by remember { mutableStateOf("Default Alarm") }
        val categories = listOf("Wake-Up", "Medication", "Appointment", "General")
        val recurrences = listOf("ONCE", "DAILY", "WEEKDAYS", "WEEKENDS")
        val sounds = listOf("Default Alarm", "Gentle Chime", "Crisp Pulse")

        AlertDialog(
            onDismissRequest = { showAddAlarmDialog = false },
            title = { Text("Create Scheduled Alarm") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = hourText,
                            onValueChange = { hourText = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Hour (0-23)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minuteText,
                            onValueChange = { minuteText = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Minute (0-59)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = labelText,
                        onValueChange = { labelText = it },
                        label = { Text("Alarm Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Category", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.take(2).forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.drop(2).forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                    Text("Schedule", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        recurrences.take(2).forEach { rec ->
                            FilterChip(
                                selected = selectedRecurring == rec,
                                onClick = { selectedRecurring = rec },
                                label = { Text(rec) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        recurrences.drop(2).forEach { rec ->
                            FilterChip(
                                selected = selectedRecurring == rec,
                                onClick = { selectedRecurring = rec },
                                label = { Text(rec) }
                            )
                        }
                    }
                    Text("Sound Profile", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        sounds.forEach { snd ->
                            FilterChip(
                                selected = selectedSound == snd,
                                onClick = { selectedSound = snd },
                                label = { Text(snd) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val h = (hourText.toIntOrNull() ?: 7).coerceIn(0, 23)
                    val m = (minuteText.toIntOrNull() ?: 0).coerceIn(0, 59)
                    val safeLabel = labelText.trim().ifBlank { "$selectedCategory Alarm" }
                    onCreateAlarm(h, m, safeLabel, selectedCategory, selectedRecurring, selectedSound)
                    showAddAlarmDialog = false
                }) { Text("Set Alarm") }
            },
            dismissButton = {
                TextButton(onClick = { showAddAlarmDialog = false }) { Text("Cancel") }
            }
        )
    }
}
